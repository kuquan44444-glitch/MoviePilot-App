package com.moviepilot.feature.dashboard

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.URI
import java.util.Base64
import java.util.Locale

internal const val DASHBOARD_MODULES_PREFS_NAME = "mp_dashboard_modules_v4"
internal const val LEGACY_DASHBOARD_MODULES_SPEC_KEY = "modules_spec"
internal const val DOWNLOADER_DASHBOARD_MODULE_ID = "downloader"

private val dashboardModulesJson = Json { ignoreUnknownKeys = true; isLenient = true }

/** 「我的」仪表盘可编排内置模块项（支持统一开关显隐与顺序编排）。 */
internal data class DashboardModuleToggle(
    val id: String,
    val title: String,
    val enabled: Boolean,
    val subtitle: String? = null,
)

/** 持久化的仪表盘模块项，仅记录稳定模块 ID 与开关状态。 */
internal data class PersistedDashboardModule(
    val id: String,
    val enabled: Boolean,
)

/** 返回「我的」仪表盘默认内置模块列表。 */
internal fun defaultBuiltinDashboardModules(): List<DashboardModuleToggle> = listOf(
    DashboardModuleToggle("media_stats", "媒体库统计", true),
    DashboardModuleToggle("storage", "存储空间", true),
    DashboardModuleToggle("downloader", "下载器", true),
    DashboardModuleToggle("cpu", "CPU 占用", true),
    DashboardModuleToggle("memory", "内存占用", true),
    DashboardModuleToggle("trend", "整理趋势", true),
    DashboardModuleToggle("bg_services", "后台服务", true),
)

/** 返回「我的」仪表盘默认模块编排顺序。 */
fun defaultDashboardModuleIds(): List<String> = defaultBuiltinDashboardModules().map { it.id }

/**
 * 为「实例地址 + 账号身份」生成 SharedPreferences 隔离键：
 * 仅规范协议、主机大小写及路径尾斜杠，保留端口、路径大小写与账号身份隔离。
 */
internal fun dashboardModulesScopeKey(serverUrl: String, userId: Int, username: String): String {
    val identity = encodeLengthPrefixedParts(
        normalizeDashboardServerUrl(serverUrl),
        userId.toString(),
        username,
    )
    return "modules_v5_" + Base64.getUrlEncoder().withoutPadding()
        .encodeToString(identity.toByteArray(Charsets.UTF_8))
}

/** 返回重置为默认状态后的完整内置模块列表。 */
internal fun defaultDashboardModules(): List<DashboardModuleToggle> = defaultBuiltinDashboardModules()

/** 判断仪表盘模块在当前 `APP_RESOURCE_SEARCH_ENABLE` 策略下是否应对用户展示与可编辑。 */
internal fun isDashboardModuleVisible(
    moduleId: String,
    resourceSearchEnabled: Boolean,
    unavailable: Set<String> = emptySet(),
): Boolean = (resourceSearchEnabled || moduleId != DOWNLOADER_DASHBOARD_MODULE_ID) && moduleId !in unavailable

/** 按当前 `APP_RESOURCE_SEARCH_ENABLE` 策略过滤可展示（及自定义弹窗中可编辑）的模块列表。 */
internal fun visibleDashboardModules(
    modules: List<DashboardModuleToggle>,
    resourceSearchEnabled: Boolean,
    unavailable: Set<String> = emptySet(),
): List<DashboardModuleToggle> = modules.filter { isDashboardModuleVisible(it.id, resourceSearchEnabled, unavailable) }

/**
 * 在保留受策略隐藏模块（如关闭资源搜索时隐藏的 `downloader`）原有条目的前提下，
 * 将指定可见模块向上或向下移动一个可见位。
 */
internal fun moveVisibleDashboardModule(
    modules: List<DashboardModuleToggle>,
    moduleId: String,
    moveUp: Boolean,
    resourceSearchEnabled: Boolean,
    unavailable: Set<String> = emptySet(),
): List<DashboardModuleToggle> {
    val visibleRawIndices = modules.indices.filter { idx ->
        isDashboardModuleVisible(modules[idx].id, resourceSearchEnabled, unavailable)
    }
    val visiblePos = visibleRawIndices.indexOfFirst { modules[it].id == moduleId }
    if (visiblePos < 0) return modules
    val targetVisiblePos = if (moveUp) visiblePos - 1 else visiblePos + 1
    if (targetVisiblePos !in visibleRawIndices.indices) return modules

    val fromRawIdx = visibleRawIndices[visiblePos]
    val toRawIdx = visibleRawIndices[targetVisiblePos]
    val mutable = modules.toMutableList()
    val item = mutable.removeAt(fromRawIdx)
    mutable.add(toRawIdx, item)
    return mutable
}

/**
 * 重置模块列表为默认编排；当 `resourceSearchEnabled == false` 时，保留隐藏的 `downloader` 模块原有开关偏好，
 * 避免用户在策略关闭期间点“恢复默认”误改后续恢复展示时的偏好。
 */
internal fun resetDashboardModulesPreservingGated(
    previousModules: List<DashboardModuleToggle>,
    previousSaved: List<PersistedDashboardModule>,
    resourceSearchEnabled: Boolean,
): List<DashboardModuleToggle> {
    val defaults = defaultDashboardModules()
    if (resourceSearchEnabled) return defaults
    val preservedDownloaderEnabled = previousModules.firstOrNull { it.id == DOWNLOADER_DASHBOARD_MODULE_ID }?.enabled
        ?: previousSaved.firstOrNull { it.id == DOWNLOADER_DASHBOARD_MODULE_ID }?.enabled
        ?: return defaults
    return defaults.map { item ->
        if (item.id == DOWNLOADER_DASHBOARD_MODULE_ID) item.copy(enabled = preservedDownloaderEnabled) else item
    }
}

/**
 * 将已保存的模块排序/开关与内置模块合并；旧版本遗留的插件/勋章条目直接丢弃。
 */
internal fun mergeDashboardModules(
    saved: List<PersistedDashboardModule>,
): List<DashboardModuleToggle> {
    val builtins = defaultBuiltinDashboardModules()
    val builtinById = builtins.associateBy { it.id }
    val seen = LinkedHashSet<String>()
    val result = mutableListOf<DashboardModuleToggle>()
    saved.forEach { entry ->
        val builtin = builtinById[entry.id]
        if (builtin != null && seen.add(entry.id)) {
            result += builtin.copy(enabled = entry.enabled)
        }
    }
    builtins.forEach { module ->
        if (seen.add(module.id)) {
            if (module.id == "cpu") {
                val memoryIndex = result.indexOfFirst { it.id == "memory" }
                if (memoryIndex >= 0) result.add(memoryIndex, module) else result += module
            } else {
                result += module
            }
        }
    }
    return result
}

/**
 * 根据用户编辑后的可见模块列表生成持久化条目：
 * 保留受策略隐藏的 `downloader` 原有偏好，避免策略恢复后丢失开关状态。
 */
internal fun reconcilePersistedDashboardModules(
    previousSaved: List<PersistedDashboardModule>,
    updatedVisible: List<DashboardModuleToggle>,
): List<PersistedDashboardModule> {
    val result = updatedVisible.map { PersistedDashboardModule(id = it.id, enabled = it.enabled) }.toMutableList()
    val visibleIds = result.mapTo(LinkedHashSet()) { it.id }
    previousSaved.forEach { entry ->
        if (entry.id == DOWNLOADER_DASHBOARD_MODULE_ID && entry.id !in visibleIds) {
            result += entry
            visibleIds += entry.id
        }
    }
    return result
}

/** 将持久化模块列表编码为 JSON 数组字符串。 */
internal fun encodePersistedDashboardModules(list: List<PersistedDashboardModule>): String =
    buildJsonArray {
        list.forEach { item ->
            add(
                buildJsonObject {
                    put("id", item.id)
                    put("enabled", item.enabled)
                },
            )
        }
    }.toString()

/** 解析新版 JSON 持久化列表；内容非法时返回空列表。 */
internal fun decodePersistedDashboardModules(raw: String): List<PersistedDashboardModule> {
    val arr = runCatching { dashboardModulesJson.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return emptyList()
    val seen = LinkedHashSet<String>()
    return arr.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val id = obj["id"]?.jsonPrimitive?.content?.trim().orEmpty()
        val enabled = obj["enabled"]?.jsonPrimitive?.booleanOrNull ?: return@mapNotNull null
        if (id.isEmpty() || !seen.add(id)) return@mapNotNull null
        PersistedDashboardModule(id = id, enabled = enabled)
    }
}

/** 解析旧版 v4 逗号分隔字符串（`id:1,id:0`），用于无感迁移已有用户的模块编排与开关设置。 */
internal fun decodeLegacyDashboardModulesSpec(raw: String): List<PersistedDashboardModule> {
    val seen = LinkedHashSet<String>()
    return raw.split(",").mapNotNull { token ->
        val sep = token.lastIndexOf(':')
        if (sep <= 0) return@mapNotNull null
        val id = token.substring(0, sep).trim()
        val flag = token.substring(sep + 1).trim()
        if (id.isEmpty() || !seen.add(id)) return@mapNotNull null
        PersistedDashboardModule(id = id, enabled = flag == "1")
    }
}

/** 读取当前实例与账号作用域下的持久化模块配置；首次读取时自动回退并迁移旧版全局配置。 */
internal fun loadPersistedDashboardModules(context: Context, scopeKey: String): List<PersistedDashboardModule> {
    val prefs = context.getSharedPreferences(DASHBOARD_MODULES_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.getString(scopeKey, null)?.takeIf { it.isNotBlank() }?.let { scopedRaw ->
        val decoded = decodePersistedDashboardModules(scopedRaw)
        if (decoded.isNotEmpty()) return decoded
    }
    val legacyRaw = prefs.getString(LEGACY_DASHBOARD_MODULES_SPEC_KEY, null)?.takeIf { it.isNotBlank() }
        ?: return emptyList()
    return decodeLegacyDashboardModulesSpec(legacyRaw)
}

/** 保存当前实例与账号作用域下的持久化模块配置。 */
internal fun savePersistedDashboardModules(
    context: Context,
    scopeKey: String,
    list: List<PersistedDashboardModule>,
) {
    context.getSharedPreferences(DASHBOARD_MODULES_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(scopeKey, encodePersistedDashboardModules(list))
        .apply()
}

private fun encodeLengthPrefixedParts(vararg parts: String): String =
    parts.joinToString(separator = "") { "${it.length}:$it" }

private fun normalizeDashboardServerUrl(serverUrl: String): String {
    val value = serverUrl.trim()
    val uri = runCatching { URI(value) }.getOrNull() ?: return value.trimEnd('/')
    val host = uri.host ?: return value.trimEnd('/')
    return buildString {
        uri.scheme?.let { append(it.lowercase(Locale.ROOT)).append(':') }
        append("//")
        uri.rawUserInfo?.let { append(it).append('@') }
        append(host.lowercase(Locale.ROOT))
        if (uri.port != -1) append(':').append(uri.port)
        append(uri.rawPath.orEmpty().trimEnd('/'))
        uri.rawQuery?.let { append('?').append(it) }
        uri.rawFragment?.let { append('#').append(it) }
    }
}
