import Foundation
import MoviePilotCore
import MoviePilotSession
import SwiftUI

/// 原生「更多」页（精简版）：资源搜索、下载、文件、整理历史、插件中心、工作流与系统工具入口已移除，
/// 本页仅保留设置入口，避免「更多」标签出现空白页。被移除功能的页面文件暂保留，待后续阶段统一删除。
@MainActor
struct NativeMoreHubPage: View {
  let snapshot: NativeSessionSnapshot
  let currentLanguage: AppLanguage
  let onNavigate: (NativeWorkspaceDestination) -> Void
  let onOpenSettings: () -> Void

  @State private var containerWidth: CGFloat = 0

  private func t(_ key: String) -> String {
    L10n.text(key, language: currentLanguage)
  }

  var body: some View {
    let resolvedWidth = NativeDeviceLayout.resolvedContainerWidth(containerWidth)
    let maxCanvasWidth: CGFloat =
      resolvedWidth >= 980 ? 960 : (resolvedWidth >= 680 ? 820 : 720)

    ZStack {
      CinematicBackground()
      ScrollView {
        VStack(alignment: .leading, spacing: 14) {
          settingsCard
        }
        .frame(maxWidth: maxCanvasWidth, alignment: .leading)
        .padding(.horizontal, NativeDeviceLayout.horizontalMargin(for: resolvedWidth))
        .padding(.top, 12)
        .padding(.bottom, 36)
        .frame(maxWidth: .infinity)
      }
      .nativeTrackContainerWidth($containerWidth)
      .scrollIndicators(.hidden)
      .modifier(NativeSoftTopScrollEdge())
      .accessibilityIdentifier("native-more-scroll")
    }
    .navigationTitle(t("更多"))
    .navigationBarTitleDisplayMode(.inline)
    .nativeTopNavigationBar()
    .toolbar {
      ToolbarItem(placement: .topBarTrailing) {
        Button(action: onOpenSettings) {
          Image(systemName: "gearshape")
        }
        .tint(.primary)
        .accessibilityLabel(t("设置"))
        .accessibilityIdentifier("native-more-settings-btn")
      }
    }
  }

  /// 设置入口卡片，与右上角齿轮进入同一设置中心。
  private var settingsCard: some View {
    Button(action: onOpenSettings) {
      CinematicPanel(padding: 16) {
        HStack(spacing: 12) {
          Image(systemName: "gearshape.fill")
            .font(.system(size: 20, weight: .semibold))
            .foregroundStyle(.primary)
            .frame(width: 28, height: 28)
            .accessibilityHidden(true)

          Text(t("设置"))
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(.primary)
            .lineLimit(1)

          Spacer(minLength: 8)

          Image(systemName: "chevron.right")
            .font(.caption2.weight(.semibold))
            .foregroundStyle(.secondary.opacity(0.55))
            .accessibilityHidden(true)
        }
        .frame(maxWidth: .infinity, minHeight: 40, alignment: .leading)
        .contentShape(Rectangle())
      }
    }
    .buttonStyle(.plain)
    .accessibilityElement(children: .combine)
    .accessibilityLabel(t("设置"))
    .accessibilityIdentifier("native-more-settings-card")
  }
}
