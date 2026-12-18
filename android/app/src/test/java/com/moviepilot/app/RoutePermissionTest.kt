package com.moviepilot.app

import com.moviepilot.rustcore.PermissionsFfi
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** 精简版入口与后端 discovery/subscribe/admin 权限边界一致。 */
class RoutePermissionTest {
    /** 非超级管理员即使无任何业务子权限，也可进入设置与个人媒体服务器账号绑定，而实例级媒体服务器配置仍受保护。 */
    @Test fun nonAdminCanAccessSettingsAndPersonalMediaServerAccountBindings() {
        val memberPermissions = PermissionsFfi(false, false, false, false, false)
        assertNull(checkRoutePermission(AppRoute.SettingsHub, memberPermissions))
        assertNull(checkRoutePermission(AppRoute.MediaServerAccountBindings, memberPermissions))
        assertNotNull(checkRoutePermission(AppRoute.MediaServersSettings, memberPermissions))
        assertNull(checkRoutePermission(AppRoute.MediaServersSettings, PermissionsFfi(false, false, false, false, true)))
    }

    /** 发现与订阅入口分别受 discovery/subscribe 子权限管控。 */
    @Test fun discoveryAndSubscribeRoutesRequireTheirPermissions() {
        val none = PermissionsFfi(false, false, false, false, false)
        assertNotNull(checkRoutePermission(AppRoute.Explore("tmdb_movies"), none))
        assertNotNull(checkRoutePermission(AppRoute.Subscriptions(), none))
        assertNotNull(checkRoutePermission(AppRoute.SubscribeHistory(), none))
        val allowed = PermissionsFfi(true, false, true, false, false)
        assertNull(checkRoutePermission(AppRoute.Explore("tmdb_movies"), allowed))
        assertNull(checkRoutePermission(AppRoute.Subscriptions(), allowed))
        assertNull(checkRoutePermission(AppRoute.SubscribeHistory(), allowed))
    }

    /** 关闭音乐时管理员同样不能通过深链进入音乐页，影视与设置入口保持可用。 */
    @Test fun musicPolicyGatesRoutesBeforeAdministratorBypass() {
        val admin = PermissionsFfi(true, true, true, true, true)
        for (route in listOf(AppRoute.Music, AppRoute.Explore("music"), AppRoute.Subscriptions("music"), AppRoute.SubscribeHistory("音乐"))) {
            assertNotNull(checkRoutePermission(route, admin, musicEnabled = false))
            assertNull(checkRoutePermission(route, admin))
        }
        assertNull(checkRoutePermission(AppRoute.Explore("tmdb_movies"), admin, musicEnabled = false))
        assertNull(checkRoutePermission(AppRoute.SettingsHub, admin, musicEnabled = false))
    }
}
