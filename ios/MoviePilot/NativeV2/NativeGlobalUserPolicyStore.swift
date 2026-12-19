// 全局用户策略仓库：原位于 NativeAgentPetManager.swift，精简版移除 Agent 宠物后独立保留，
// 继续为音乐/资源搜索等业务入口提供服务端策略门禁。
import Foundation
import MoviePilotAPI
import MoviePilotCore
import MoviePilotSession
import SwiftUI
import UIKit

/// 当前登录会话作用域的全局用户策略仓库：
/// - 单点请求并去重 `GET /api/v1/system/global/user`，统一提供 `AI_AGENT_ENABLE`、`AI_AGENT_HIDE_ENTRY`、
///   `AI_AGENT_PET` 与 `APP_RESOURCE_SEARCH_ENABLE`；
/// - 后端未下发或请求失败时保持默认策略（`isResourceSearchEnabled == true`），避免误伤旧版服务端；
/// - 登出或切换服务时通过 `resetAll()` 彻底清空，防止旧服务策略泄露。
@MainActor
final class NativeGlobalUserPolicyStore: ObservableObject {
  private static var current: NativeGlobalUserPolicyStore?

  /// 返回与当前登录会话匹配的全局用户策略仓库单例。
  static func shared(for session: NativeSession) -> NativeGlobalUserPolicyStore {
    if let existing = current, existing.session.scope == session.scope {
      return existing
    }
    current?.cancelTasks()
    let created = NativeGlobalUserPolicyStore(session: session)
    current = created
    return created
  }

  /// 清除当前会话仓库并取消在途请求，确保切服或登出后策略回到默认值。
  static func resetAll() {
    current?.cancelTasks()
    current = nil
  }

  let session: NativeSession

  @Published private(set) var policy: GlobalUserPolicy = .default
  @Published private(set) var hasLoadedOnce = false

  private var inFlightTask: Task<GlobalUserPolicy?, Never>?

  private init(session: NativeSession) {
    self.session = session
  }

  /// 当前服务端是否允许 APP 展示站点资源搜索与关联入口。
  var isResourceSearchEnabled: Bool {
    policy.isResourceSearchEnabled
  }

  /// 全局音乐策略即时控制业务入口，缺省开启以兼容旧后端。
  var isMusicEnabled: Bool { policy.isMusicEnabled }

  /// 取消在途的全局策略同步任务。
  func cancelTasks() {
    inFlightTask?.cancel()
    inFlightTask = nil
  }

  /// 首次进入主壳时触发一次后台同步，避免重复请求。
  func bootstrapIfNeeded() {
    guard !hasLoadedOnce, inFlightTask == nil else { return }
    refresh()
  }

  /// 主动刷新一次全局用户策略，自动复用当前在途请求。
  func refresh() {
    _ = startOrJoinFetch()
  }

  /// 确保至少完成一次策略读取（供冷启动深链门禁等待）；已加载时直接返回当前快照。
  func ensureLoaded() async -> GlobalUserPolicy {
    if hasLoadedOnce {
      return policy
    }
    _ = await fetchLatestPolicy()
    return policy
  }

  /// 读取最新策略并复用同一时刻的在途网络请求，请求失败时返回 `nil` 并保留当前状态。
  func fetchLatestPolicy() async -> GlobalUserPolicy? {
    let task = startOrJoinFetch()
    return await task.value
  }

  /// 启动或复用正在进行的 `GET /api/v1/system/global/user` 请求。
  @discardableResult
  private func startOrJoinFetch() -> Task<GlobalUserPolicy?, Never> {
    if let existing = inFlightTask {
      return existing
    }
    let session = self.session
    let task = Task<GlobalUserPolicy?, Never> { @MainActor [weak self] in
      let fetched: GlobalUserPolicy?
      do {
        let ep = try APIEndpoint(path: ["system", "global", "user"], responseContract: .payload)
        let raw = try await session.requestPayload(ep).value
        fetched = GlobalUserPolicy.parse(from: raw)
      } catch {
        fetched = nil
      }
      guard let self else { return fetched }
      self.inFlightTask = nil
      guard !Task.isCancelled else { return nil }
      if let fetched {
        self.policy = fetched
        self.hasLoadedOnce = true
      }
      return fetched
    }
    inFlightTask = task
    return task
  }
}

