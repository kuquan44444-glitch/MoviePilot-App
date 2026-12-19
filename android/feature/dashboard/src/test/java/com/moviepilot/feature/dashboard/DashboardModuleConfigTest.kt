package com.moviepilot.feature.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 「我的」自定义内置模块合并、迁移、排序与隔离单元测试（精简版：无插件/勋章模块）。 */
class DashboardModuleConfigTest {

    @Test
    fun mergeDropsLegacyPluginAndCommunityEntries() {
        val saved = listOf(
            PersistedDashboardModule("community", true),
            PersistedDashboardModule("plugin_widgets", false),
            PersistedDashboardModule("plugin:abc", true),
            PersistedDashboardModule("media_stats", false),
        )
        val merged = mergeDashboardModules(saved)
        assertEquals("media_stats", merged.first().id)
        assertFalse(merged.first().enabled)
        assertFalse(merged.any { it.id == "community" || it.id.startsWith("plugin") })
        assertEquals(defaultBuiltinDashboardModules().size, merged.size)
    }

    @Test
    fun persistedModulesJsonRoundTripAndMalformedFallback() {
        val input = listOf(
            PersistedDashboardModule("media_stats", true),
            PersistedDashboardModule("storage", false),
        )
        assertEquals(input, decodePersistedDashboardModules(encodePersistedDashboardModules(input)))
        assertTrue(decodePersistedDashboardModules("not-json").isEmpty())
    }

    @Test
    fun dashboardModulesScopeKeyNormalizesAndIsolatesCorrectly() {
        assertEquals(
            dashboardModulesScopeKey("https://example.test/Base/", 1, "Admin"),
            dashboardModulesScopeKey("HTTPS://EXAMPLE.TEST/Base///", 1, "Admin"),
        )
        val distinctScopes = listOf(
            dashboardModulesScopeKey("https://example.test/Base", 1, "Admin"),
            dashboardModulesScopeKey("http://example.test/Base", 1, "Admin"),
            dashboardModulesScopeKey("https://example.test:8443/Base", 1, "Admin"),
            dashboardModulesScopeKey("https://example.test/base", 1, "Admin"),
            dashboardModulesScopeKey("https://example.test/Base", 2, "Admin"),
            dashboardModulesScopeKey("https://example.test/Base", 1, "admin"),
        )
        assertEquals(distinctScopes.size, distinctScopes.distinct().size)
    }

    @Test
    fun resourceSearchDisabledHidesDownloaderModuleWhilePreservingStoredPreference() {
        val saved = listOf(
            PersistedDashboardModule("media_stats", true),
            PersistedDashboardModule("storage", true),
            PersistedDashboardModule(DOWNLOADER_DASHBOARD_MODULE_ID, false),
            PersistedDashboardModule("cpu", true),
            PersistedDashboardModule("memory", true),
        )
        val merged = mergeDashboardModules(saved)
        assertTrue(visibleDashboardModules(merged, resourceSearchEnabled = true)
            .any { it.id == DOWNLOADER_DASHBOARD_MODULE_ID })
        val visibleWhenDisabled = visibleDashboardModules(merged, resourceSearchEnabled = false)
        assertFalse(visibleWhenDisabled.any { it.id == DOWNLOADER_DASHBOARD_MODULE_ID })

        val movedUp = moveVisibleDashboardModule(merged, "cpu", moveUp = true, resourceSearchEnabled = false)
        assertEquals(
            listOf("media_stats", "cpu", "storage", "memory", "trend", "bg_services"),
            visibleDashboardModules(movedUp, resourceSearchEnabled = false).map { it.id },
        )
        val persisted = reconcilePersistedDashboardModules(saved, visibleWhenDisabled)
        assertFalse(persisted.first { it.id == DOWNLOADER_DASHBOARD_MODULE_ID }.enabled)

        val resetWhileDisabled = resetDashboardModulesPreservingGated(movedUp, saved, resourceSearchEnabled = false)
        assertFalse(resetWhileDisabled.first { it.id == DOWNLOADER_DASHBOARD_MODULE_ID }.enabled)
        val resetWhileEnabled = resetDashboardModulesPreservingGated(movedUp, saved, resourceSearchEnabled = true)
        assertTrue(resetWhileEnabled.first { it.id == DOWNLOADER_DASHBOARD_MODULE_ID }.enabled)
    }
}
