package com.moviepilot.app


import com.moviepilot.rustbridge.moviePilotCoreText
import com.moviepilot.designsystem.rememberMoviePilotStrings
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.moviepilot.designsystem.AdaptiveDeviceLayout
import com.moviepilot.designsystem.CinematicAmbientGradient
import com.moviepilot.designsystem.FloatingNavigationRail
import com.moviepilot.designsystem.LocalBottomOverlayInset
import com.moviepilot.designsystem.LocalHazeState
import com.moviepilot.designsystem.LocalMediaZoomController
import com.moviepilot.designsystem.LocalPetPageKey
import com.moviepilot.designsystem.LocalMoviePilotColors
import com.moviepilot.designsystem.LocalNativeAppLanguage
import com.moviepilot.designsystem.LocalNativeAppLanguageSelection
import com.moviepilot.designsystem.LocalSnackbarHostState
import com.moviepilot.designsystem.NativeLanguagePreferences
import com.moviepilot.designsystem.moviePilotStringsFor
import com.moviepilot.designsystem.nativeSystemLanguage
import com.moviepilot.designsystem.MainTab
import com.moviepilot.designsystem.MediaZoomDismissContainer
import com.moviepilot.designsystem.MediaZoomTransitionController
import com.moviepilot.designsystem.MoviePilotBottomNavigationBar
import com.moviepilot.designsystem.PlaybackPreferencesStore
import com.moviepilot.designsystem.AndroidKeepAlivePreferencesStore
import com.moviepilot.designsystem.SystemNotificationPreferencesStore
import com.moviepilot.designsystem.rememberIsTelevision
import com.moviepilot.designsystem.remotePageFocus
import com.moviepilot.designsystem.moviePilotText
import com.moviepilot.feature.auth.LoginScreen
import com.moviepilot.feature.auth.ServerConnectionScreen
import com.moviepilot.feature.dashboard.DashboardScreen
import com.moviepilot.feature.dashboard.MessagesCenterScreen
import com.moviepilot.feature.discover.DiscoverScreen
import com.moviepilot.feature.discover.ExploreScreen
import com.moviepilot.feature.discover.GlobalSearchScreen
import com.moviepilot.feature.discover.GlobalSearchState
import com.moviepilot.feature.discover.MediaServerLibraryScreen
import com.moviepilot.feature.discover.MusicAlbumDetailScreen
import com.moviepilot.feature.discover.MusicArtistDetailScreen
import com.moviepilot.feature.discover.MusicDiscoveryScreen
import com.moviepilot.feature.library.LocalBlurayResolver
import com.moviepilot.feature.library.LocalSmbRuntime
import com.moviepilot.feature.media.MediaDetailScreen
import com.moviepilot.feature.media.MediaSeasonDetailScreen
import com.moviepilot.feature.media.MediaServerDetailScreen
import com.moviepilot.feature.media.PersonDetailScreen
import com.moviepilot.feature.settings.AppearanceSettingsScreen
import com.moviepilot.feature.settings.MediaServerAccountBindingsScreen
import com.moviepilot.feature.settings.MediaServersSettingsScreen
import com.moviepilot.feature.settings.PlaybackPreferencesScreen
import com.moviepilot.feature.settings.PlaybackInfoPreferencesScreen
import com.moviepilot.feature.settings.SubtitleFontsScreen
import com.moviepilot.feature.settings.SettingsHubScreen
import com.moviepilot.feature.subscribe.SubscribeHistoryScreen
import com.moviepilot.feature.subscribe.SubscriptionsScreen
import com.moviepilot.medal3d.CommunityProfile
import com.moviepilot.medal3d.NativeCommunityMedalShowcaseOverlay
import com.moviepilot.media.FloatingMiniMusicBar
import com.moviepilot.media.LocalPlaybackHistoryStore
import com.moviepilot.media.EmbeddedAudioMetadataFetcher
import com.moviepilot.media.expandMultipartPlayback
import com.moviepilot.media.MediaPlaybackRequest
import com.moviepilot.media.bluray.BlurayMenuScreen
import com.moviepilot.media.bluray.BlurayNative
import com.moviepilot.media.bluray.hasBdjFiles
import com.moviepilot.media.ExternalPlaybackService
import com.moviepilot.media.ExternalPlayerLauncher
import com.moviepilot.media.ExternalPlayerPicker
import com.moviepilot.media.NativeMediaPlayerOverlay
import com.moviepilot.media.PlaybackServiceBridge
import com.moviepilot.media.QueueTrackSpec
import com.moviepilot.media.SubtitleTrackItem
import com.moviepilot.media.buildConfiguredExoPlayer
import com.moviepilot.rustbridge.MediaCardItem
import com.moviepilot.rustbridge.MediaPersonDto
import com.moviepilot.rustbridge.MediaSeasonDto
import com.moviepilot.rustbridge.MediaServerLibraryDto
import com.moviepilot.rustbridge.MoviePilotCoreText
import com.moviepilot.rustbridge.MoviePilotRepository
import com.moviepilot.rustbridge.NativeSecretStore
import com.moviepilot.rustbridge.MusicAlbumDto
import com.moviepilot.rustbridge.PlaybackChapterDto
import com.moviepilot.rustbridge.PlaybackSyncSessionTracker
import com.moviepilot.rustbridge.RustCoreBridge
import com.moviepilot.rustbridge.SessionState
import com.moviepilot.rustcore.PermissionsFfi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.random.Random

/** 主壳路由目的栈条目（覆盖全部业务页面、分类探索、媒体库、音乐专辑/艺人页、人物页、消息页、渠道授权、插件宿主与全部设置模块）。 */
sealed interface AppRoute {
    data object TabRoot : AppRoute
    data class Explore(val source: String = "tmdb_movies") : AppRoute
    data object SettingsHub : AppRoute
    data class GlobalSearch(val query: String = "", val kind: String = "media") : AppRoute
    data class MediaDetail(val item: MediaCardItem) : AppRoute
    data class MediaSeasonDetail(
        val seriesItem: MediaCardItem,
        val season: MediaSeasonDto,
        val seriesItemId: String = "",
        val server: String = "",
    ) : AppRoute
    data class MediaServerDetail(
        val itemId: String,
        val server: String,
        val fallbackTitle: String = "",
        val fallbackPoster: String? = null,
    ) : AppRoute
    data class BlurayMenu(
        val title: String = "",
        val poster: String? = null,
        val localSourceReference: String? = null,
        val discRoot: String? = null,
        val itemId: String = "",
        val server: String = "",
        val resumePositionMs: Long = 0L,
        val chapters: List<PlaybackChapterDto> = emptyList(),
        /** 非空表示 ISO 镜像，盘内路径由 UDF 解析。 */
        val isoPath: String? = null,
        /** Emby stream-info 返回的官方播放会话，用于蓝光正片进度上报。 */
        val embyPlaySessionId: String? = null,
        val embyMediaSourceId: String? = null,
    ) : AppRoute
    data class PersonDetail(val person: MediaPersonDto) : AppRoute
    data class MediaServerLibrary(val library: MediaServerLibraryDto) : AppRoute
    data object Messages : AppRoute
    data object Music : AppRoute
    data class MusicAlbumDetail(val album: MusicAlbumDto) : AppRoute
    data class MusicArtistDetail(
        val artistId: String,
        val artistName: String,
        val source: String = "musicbrainz",
    ) : AppRoute
    data class Subscriptions(val category: String? = null) : AppRoute
    data class SubscribeHistory(val initialType: String = "电影") : AppRoute
    data object MediaServersSettings : AppRoute
    data object MediaServerAccountBindings : AppRoute
    data object PlaybackSettings : AppRoute
    data object PlaybackInfoSettings : AppRoute
    data object SubtitleFonts : AppRoute
    data object Appearance : AppRoute
}

/** 单个子路由的身份及内存上下文；搜索状态与条目同寿命，不随详情画面退出 Composition 而重建。 */
internal data class BackStackEntry(
    val stateKey: String,
    val route: AppRoute,
    val searchState: GlobalSearchState? = (route as? AppRoute.GlobalSearch)?.let {
        GlobalSearchState(it.query, it.kind)
    },
)

/** 全局音乐策略覆盖导航、专辑/艺人详情及分类订阅深链。 */
internal fun isMusicRoute(route: AppRoute): Boolean = when (route) {
    AppRoute.Music, is AppRoute.MusicAlbumDetail, is AppRoute.MusicArtistDetail -> true
    is AppRoute.Explore -> route.source == "music"
    is AppRoute.Subscriptions -> route.category == "music"
    is AppRoute.SubscribeHistory -> route.initialType == "音乐"
    else -> false
}

/**
 * 校验目标路由是否满足音乐策略及当前用户的 `PermissionsFfi` RBAC 权限；
 * 返回 `null` 代表放行，非空字符串代表拦截原因。
 */
internal fun checkRoutePermission(
    route: AppRoute,
    perms: PermissionsFfi,
    musicEnabled: Boolean = true,
): String? {
    if (!musicEnabled && isMusicRoute(route)) return moviePilotCoreText("当前服务器已关闭音乐功能")
    if (perms.admin) return null
    return when (route) {
        AppRoute.MediaServersSettings,
        -> moviePilotCoreText("当前账号无管理员权限")

        is AppRoute.Explore,
        AppRoute.Music,
        is AppRoute.MusicAlbumDetail,
        is AppRoute.MusicArtistDetail,
        -> if (perms.discovery) null else moviePilotCoreText("当前账号无探索与发现权限")

        is AppRoute.Subscriptions,
        is AppRoute.SubscribeHistory,
        -> if (perms.subscribe) null else moviePilotCoreText("当前账号无订阅管理权限")

        else -> null
    }
}

private fun isMeteredCellularOnly(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
        !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
        !caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
}

/**
 * MoviePilot Android Material Design 3 根容器与全局播放协调器：
 * 1. 维护 3 个一级 Tab 各自独立的子路由栈（`tabStacks`）并配合 `rememberSaveableStateHolder` 保活状态；
 * 2. 窄屏提供 3+1 分离式磨砂玻璃底栏，宽屏常驻左侧 `FloatingNavigationRail`；
 * 3. 全局托管后台音乐 `ExoPlayer`、Media3 系统媒体通知栏/锁屏会话、延迟解析队列自动连播、15 秒持续进度上报（最小化至迷你条绝不误报 `stopped`）与受管缓存清理；
 * 4. 在 401 会话过期、主动登出与实例切换时自动终止会话绑定播放并保留本机离线媒体播放。
 */
@Composable
fun MoviePilotRootShell(
    repository: MoviePilotRepository,
    incomingDeepLink: String?,
    incomingDeepLinkOrigin: String? = null,
    incomingExternalMedia: MediaPlaybackRequest?,
    onConsumeDeepLink: () -> Unit = {},
    onConsumeExternalMedia: () -> Unit = {},
    onConsumeIncoming: () -> Unit = {
        onConsumeDeepLink()
        onConsumeExternalMedia()
    },
) {
    val strings = rememberMoviePilotStrings()
    val context = LocalContext.current
    val activity = context as? Activity
    val colors = LocalMoviePilotColors.current
    val scope = rememberCoroutineScope()
    val session by repository.session.collectAsState()
    val savedServers by repository.savedServers.collectAsState()
    val musicFeatureEnabled by repository.musicEnabled.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val saveableStateHolder = rememberSaveableStateHolder()
    val localHistoryStore = remember(context) { LocalPlaybackHistoryStore(context) }
    val medalJson = remember { Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true } }

    var allowSelfSignedTls by remember { mutableStateOf(repository.secretStore.allowSelfSignedTls) }
    var isSwitchingServer by rememberSaveable { mutableStateOf(false) }
    val languages = remember(context.applicationContext) { NativeLanguagePreferences(context) }
    val systemLanguage = nativeSystemLanguage()
    val connectedUrl = when (val current = session) {
        is SessionState.Authenticated -> current.serverUrl
        is SessionState.NeedsLogin -> current.serverUrl
        SessionState.Unconnected -> null
    }
    val localeInstanceId = remember(connectedUrl) { connectedUrl?.let { NativeSecretStore.instanceId(it) } }
    val isChoosingServer = session is SessionState.Unconnected || isSwitchingServer
    val activeLanguage = localeInstanceId?.let(languages::stored) ?: systemLanguage
    val currentLanguage = if (isChoosingServer) languages.pending() ?: activeLanguage else activeLanguage
    LaunchedEffect(localeInstanceId, activeLanguage) {
        repository.transport.setRequestLanguage(activeLanguage.tag)
    }
    // 非 Compose 层（仓库/插件宿主/通知）固定文案随当前界面语言注册；
    // 在子组合前同步注册，语言切换当帧即可读到新译文。
    remember(context, currentLanguage) {
        val coreStrings = moviePilotStringsFor(context, currentLanguage)
        MoviePilotCoreText.register({ key, arguments -> coreStrings.text(key, *arguments) }, currentLanguage.tag)
        AndroidPushProvider.ensureChannels(context)
        coreStrings
    }
    var selectedTabId by rememberSaveable { mutableStateOf(MainTab.Discover.id) }
    val selectedTab = MainTab.entries.firstOrNull { it.id == selectedTabId } ?: MainTab.Discover
    val visitedTabs = remember { mutableStateListOf(MainTab.Discover) }
    LaunchedEffect(selectedTab) {
        if (selectedTab !in visitedTabs) {
            visitedTabs.add(selectedTab)
        }
    }

    var nextEntrySeq by rememberSaveable { mutableIntStateOf(1) }
    val tabStacks = remember {
        mutableStateMapOf<MainTab, List<BackStackEntry>>(
            MainTab.Discover to emptyList(),
            MainTab.Subscribe to emptyList(),
            MainTab.Dashboard to emptyList(),
        )
    }

    val isTelevision = rememberIsTelevision()
    val isWideCanvas = AdaptiveDeviceLayout.isWideCanvas() || isTelevision
    val mediaZoomController = remember { MediaZoomTransitionController() }
    var activePlayerRequest by remember { mutableStateOf<MediaPlaybackRequest?>(null) }
    var bgAudioRequest by remember { mutableStateOf<MediaPlaybackRequest?>(null) }
    var bgAudioPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var bgAudioPlaying by remember { mutableStateOf(false) }
    var audioShuffleEnabled by rememberSaveable { mutableStateOf(false) }
    var audioRepeatMode by rememberSaveable { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var pendingCellularRequest by remember { mutableStateOf<MediaPlaybackRequest?>(null) }
    var pendingExternalRequest by remember { mutableStateOf<MediaPlaybackRequest?>(null) }
    var cellularConfirmedInSession by rememberSaveable { mutableStateOf(false) }
    var activeMedalShowcase by remember { mutableStateOf<Pair<CommunityProfile, String>?>(null) }

    var isInPipMode by remember(activity) {
        mutableStateOf(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) activity?.isInPictureInPictureMode == true else false)
    }
    DisposableEffect(activity) {
        val comp = activity as? ComponentActivity
        val pipListener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPipMode = info.isInPictureInPictureMode
        }
        comp?.addOnPictureInPictureModeChangedListener(pipListener)
        onDispose {
            comp?.removeOnPictureInPictureModeChangedListener(pipListener)
        }
    }

    fun currentSelectedTab(): MainTab =
        MainTab.entries.firstOrNull { it.id == selectedTabId } ?: MainTab.Discover

    fun currentActiveInstanceUrl(): String = when (val cur = repository.session.value) {
        is SessionState.Authenticated -> cur.serverUrl
        is SessionState.NeedsLogin -> cur.serverUrl
        SessionState.Unconnected -> ""
    }

    val activeInstanceUrl = currentActiveInstanceUrl()

    // 启动时清扫上次异常退出遗留的远程存储播放临时缓存文件
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "mp_storage_playback")
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { f -> runCatching { f.delete() } }
            }
        }
    }

    fun deleteTempFileIfUnused(tempPath: String?, keepPaths: Set<String?> = emptySet()) {
        if (tempPath.isNullOrBlank() || tempPath in keepPaths) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val f = File(tempPath)
                if (f.isFile && f.canonicalPath.startsWith(context.cacheDir.canonicalPath)) {
                    f.delete()
                }
            }
        }
    }

    val activeStack = tabStacks[selectedTab].orEmpty()
    val currentRoute: AppRoute = activeStack.lastOrNull()?.route ?: AppRoute.TabRoot
    val currentStateKey: String = activeStack.lastOrNull()?.stateKey ?: "tab_root_${selectedTab.id}"

    /** 清空标签下的路由及其私有搜索上下文，最终离开后不能复用旧结果。 */
    fun clearTabStack(tab: MainTab) {
        tabStacks[tab].orEmpty().forEach { entry ->
            entry.searchState?.close()
            saveableStateHolder.removeState(entry.stateKey)
            mediaZoomController.releaseRoute(entry.stateKey)
        }
        tabStacks[tab] = emptyList()
    }

    fun clearAllNavigationAndWebSession() {
        MainTab.entries.forEach { tab ->
            clearTabStack(tab)
            saveableStateHolder.removeState("tab_root_${tab.id}")
        }
        mediaZoomController.clear()
        visitedTabs.clear()
        visitedTabs.add(MainTab.Discover)
        selectedTabId = MainTab.Discover.id
    }

    fun onTabBarClick(tab: MainTab) {
        // 始终实时读取 MutableState 中的 selectedTabId，避免 Compose Strong Skipping 记忆化局部函数引用时捕获首帧 Discover 快照。
        when (resolveMainTabClick(currentTab = currentSelectedTab(), clickedTab = tab, hasSubStack = tabStacks[tab].orEmpty().isNotEmpty())) {
            MainTabClickAction.SwitchTab -> selectedTabId = tab.id
            MainTabClickAction.ClearActiveStack -> clearTabStack(tab)
            MainTabClickAction.NoOp -> Unit
        }
    }

    /** 每次入栈创建独立条目，重复搜索入口也不会与仍在栈中的搜索共享结果。 */
    fun pushRoute(route: AppRoute, targetTab: MainTab = currentSelectedTab()) {
        if (route == AppRoute.TabRoot) {
            clearTabStack(targetTab)
            selectedTabId = targetTab.id
            return
        }
        val auth = repository.session.value as? SessionState.Authenticated
        if (auth != null) {
            val deniedReason = checkRoutePermission(route, auth.permissions, repository.musicEnabled.value)
            if (deniedReason != null) {
                scope.launch { snackbarHostState.showSnackbar(deniedReason) }
                return
            }
        }
        if (targetTab != currentSelectedTab()) {
            selectedTabId = targetTab.id
        }
        val currentList = tabStacks[targetTab].orEmpty()
        val entry = BackStackEntry(
            stateKey = "sub_${targetTab.id}_${nextEntrySeq++}",
            route = route,
        )
        if (!isTelevision && (route is AppRoute.MediaDetail || route is AppRoute.MediaServerDetail)) {
            mediaZoomController.bindPendingToRoute(entry.stateKey)
        }
        tabStacks[targetTab] = currentList + entry
    }

    /** 只销毁实际弹出的条目，详情返回时保留其下方搜索条目的完整状态。 */
    fun popRoute() {
        val activeTab = currentSelectedTab()
        val currentList = tabStacks[activeTab].orEmpty()
        if (currentList.isNotEmpty()) {
            val popped = currentList.last()
            popped.searchState?.close()
            saveableStateHolder.removeState(popped.stateKey)
            tabStacks[activeTab] = currentList.dropLast(1)
        }
    }

    /** 智能分发媒体卡片跳转：携带 `serverItemId` 与 `serverName` 的已入库卡片直达 `MediaServerDetailScreen`。 */
    fun openMediaSmart(item: MediaCardItem) {
        if (!item.serverItemId.isNullOrBlank() && !item.serverName.isNullOrBlank()) {
            pushRoute(
                AppRoute.MediaServerDetail(
                    itemId = item.serverItemId!!,
                    server = item.serverName!!,
                    fallbackTitle = item.title,
                    fallbackPoster = item.posterPath,
                ),
            )
        } else {
            pushRoute(AppRoute.MediaDetail(item))
        }
    }

    var bgAudioSyncTracker by remember { mutableStateOf<PlaybackSyncSessionTracker?>(null) }
    var bgAudioStartedSent by remember { mutableStateOf(false) }

    /** 确认设备能打开对应蓝光菜单，再探测本机路径。 */
    suspend fun probeBlurayPathReachable(embyPath: String): Boolean {
        if (!BlurayNative.supportsMenu(embyPath.endsWith(".iso", ignoreCase = true))) return false
        return runCatching {
            LocalSmbRuntime.initialize(context)
            LocalBlurayResolver.isReachable(embyPath)
        }.getOrElse { failure ->
            if (failure is CancellationException) throw failure
            false
        }
    }

    /** 解析原盘路径并打开蓝光导航；返回 false 表示不可访问，调用方回落直接续播。 */
    suspend fun openBlurayMenuRoute(
        menuTitle: String,
        menuPoster: String?,
        embyPath: String?,
        itemId: String,
        server: String,
        resumeMs: Long,
        chapters: List<PlaybackChapterDto>,
        embyPlaySessionId: String?,
        embyMediaSourceId: String?,
    ): Boolean {
        if (embyPath.isNullOrBlank() || !BlurayNative.supportsMenu(embyPath.endsWith(".iso", ignoreCase = true))) return false
        val target = withContext(Dispatchers.IO) {
            LocalSmbRuntime.initialize(context)
            LocalBlurayResolver.resolve(embyPath)
        } ?: return false
        if (!BlurayNative.supportsMenu(target.isoPath != null)) return false
        pushRoute(
            AppRoute.BlurayMenu(
                menuTitle,
                menuPoster,
                target.sourceReference,
                target.discRoot,
                itemId,
                server,
                resumeMs,
                chapters,
                target.isoPath,
                embyPlaySessionId,
                embyMediaSourceId,
            ),
        )
        return true
    }

    fun dispatchAudioSync(
        req: MediaPlaybackRequest?,
        trigger: String,
        posMs: Long,
        durMs: Long,
        isPaused: Boolean,
    ) {
        val r = req ?: return
        if (r.itemId.isBlank() || r.server.isBlank()) return
        val tracker = bgAudioSyncTracker ?: PlaybackSyncSessionTracker(r.playSessionId.orEmpty()).also {
            bgAudioSyncTracker = it
        }
        val decision = tracker.step(
            trigger = trigger,
            positionMs = posMs,
            durationMs = durMs.takeIf { it > 0L },
            isPaused = isPaused,
        )
        if (decision.state == "started") {
            bgAudioStartedSent = true
        }
        repository.playbackProgressReporter.enqueueDecision(
            repository = repository,
            itemId = r.itemId,
            server = r.server,
            mediaSourceId = r.mediaSourceId.ifBlank { null },
            decision = decision,
            playSessionId = r.playSessionId,
            durationMs = durMs.takeIf { it > 0L },
        )
    }

    fun releaseBackgroundAudio(reportStopped: Boolean = true) {
        val prevPlayer = bgAudioPlayer
        val prevReq = bgAudioRequest
        val instanceUrl = currentActiveInstanceUrl()
        if (prevPlayer != null && prevReq != null) {
            val pos = prevPlayer.currentPosition.coerceAtLeast(0L)
            val dur = prevPlayer.duration.coerceAtLeast(0L)
            localHistoryStore.recordPlaybackProgress(instanceUrl, prevReq.server, prevReq.localResumeId, pos, dur)
            if (reportStopped) {
                dispatchAudioSync(prevReq, "stop", pos, dur, isPaused = true)
            }
        }
        PlaybackServiceBridge.detachIfMatching(prevPlayer)
        prevPlayer?.release()
        bgAudioPlayer = null
        bgAudioRequest = null
        bgAudioSyncTracker = null
        bgAudioStartedSent = false
        bgAudioPlaying = false
        deleteTempFileIfUnused(prevReq?.tempFilePath, keepPaths = setOf(activePlayerRequest?.tempFilePath))
    }

    /** 登出、凭据失效或切换实例时，同时撤销内播与外部播放器仍在使用的会话资源。 */
    fun stopSessionBoundPlayback() {
        if (pendingExternalRequest?.isSessionBound == true) pendingExternalRequest = null
        pendingCellularRequest?.takeIf { it.isSessionBound }?.let {
            it.blurayMainPlayback?.close()
            pendingCellularRequest = null
        }
        ExternalPlaybackService.stop(context, onlySessionBound = true)
        if (bgAudioRequest?.isSessionBound == true) {
            releaseBackgroundAudio(reportStopped = false)
        }
        val activeReq = activePlayerRequest
        if (activeReq != null && activeReq.isSessionBound) {
            activePlayerRequest = null
            deleteTempFileIfUnused(activeReq.tempFilePath, keepPaths = setOf(bgAudioRequest?.tempFilePath))
        }
    }

    /** 统一补齐延迟清单、同源鉴权与直连降级路由，供内播和外播共用。 */
    suspend fun resolvePlayableRequest(incoming: MediaPlaybackRequest): MediaPlaybackRequest? {
        val rawReq = expandMultipartPlayback(repository, incoming) ?: return null
        val instanceUrl = currentActiveInstanceUrl()
        if (rawReq.url.isNotBlank()) {
            val resolvedOrigin = rawReq.originUrl.ifBlank { instanceUrl.ifBlank { rawReq.url } }
            val resolvedSameOriginHeaders = rawReq.sameOriginHeaders.ifEmpty {
                if (instanceUrl.isNotBlank()) repository.buildPlaybackHeaders(instanceUrl) else rawReq.headers
            }
            val cachedPlan = repository.playbackRouteResolver.lookupPlanForUrl(rawReq.url)
            val resolvedStreamHeaders = rawReq.streamHeaders.ifEmpty {
                cachedPlan?.active?.headers.orEmpty()
            }
            val resolvedRouteKind = rawReq.activeRouteKind.ifBlank {
                cachedPlan?.active?.kind.orEmpty()
            }
            val resolvedFallbacks = rawReq.fallbackRoutes.ifEmpty {
                cachedPlan?.fallbacks.orEmpty()
            }
            val inferredFallback = rawReq.proxyFallbackUrl ?: resolvedFallbacks.lastOrNull { it.kind == "mp_proxy" }?.url ?: run {
                if (
                    rawReq.isSessionBound &&
                    rawReq.itemId.isNotBlank() &&
                    !rawReq.itemId.startsWith("file:") &&
                    !rawReq.itemId.startsWith("local:") &&
                    !rawReq.itemId.startsWith("external:") &&
                    instanceUrl.isNotBlank() &&
                    !RustCoreBridge.containsUrl(instanceUrl, rawReq.url)
                ) {
                    val q = buildList {
                        add("itemid" to rawReq.itemId)
                        if (rawReq.server.isNotBlank()) add("server" to rawReq.server)
                        if (rawReq.mediaSourceId.isNotBlank()) add("media_source_id" to rawReq.mediaSourceId)
                    }
                    runCatching { RustCoreBridge.buildEndpointUrl(instanceUrl, listOf("mediaserver", "stream"), q) }.getOrNull()
                } else {
                    null
                }
            }
            return rawReq.copy(
                originUrl = resolvedOrigin,
                sameOriginHeaders = resolvedSameOriginHeaders,
                streamHeaders = resolvedStreamHeaders,
                proxyFallbackUrl = inferredFallback,
                activeRouteKind = resolvedRouteKind,
                fallbackRoutes = resolvedFallbacks,
                allowSelfSignedTls = rawReq.allowSelfSignedTls || repository.secretStore.allowSelfSignedTls,
            )
        }
        return when (val spec = rawReq.lazySpec) {
            is QueueTrackSpec.DirectUrl -> rawReq.copy(
                url = spec.url,
                originUrl = rawReq.originUrl.ifBlank { instanceUrl.ifBlank { spec.url } },
                sameOriginHeaders = rawReq.sameOriginHeaders.ifEmpty {
                    if (instanceUrl.isNotBlank()) repository.buildPlaybackHeaders(instanceUrl) else rawReq.headers
                },
                allowSelfSignedTls = rawReq.allowSelfSignedTls || repository.secretStore.allowSelfSignedTls,
            )

            is QueueTrackSpec.MusicQuery -> {
                val manifest = repository.fetchMusicStreamInfo(
                    title = spec.title,
                    artist = spec.artist,
                    album = spec.album,
                ) ?: return null
                val lrc = manifest.lyricsUrl?.let { repository.downloadSameOriginText(it) }
                rawReq.copy(
                    url = manifest.contentUrl,
                    title = manifest.title.ifBlank { rawReq.title },
                    isAudio = true,
                    lyricsLrc = lrc,
                    headers = manifest.headers,
                    sameOriginHeaders = manifest.sameOriginHeaders,
                    streamHeaders = manifest.streamHeaders,
                    proxyFallbackUrl = manifest.proxyFallbackUrl,
                    activeRouteKind = manifest.activeRouteKind,
                    fallbackRoutes = manifest.fallbackRoutes,
                    originUrl = manifest.originUrl.ifBlank { instanceUrl.ifBlank { manifest.contentUrl } },
                    allowSelfSignedTls = repository.secretStore.allowSelfSignedTls,
                    itemId = manifest.itemId,
                    server = manifest.server,
                    serverType = manifest.serverType,
                    mediaSourceId = manifest.mediaSourceId.orEmpty(),
                    playSessionId = manifest.playSessionId,
                    progressSyncMode = manifest.progressSyncMode,
                )
            }

            is QueueTrackSpec.MediaServerItem -> {
                val manifest = repository.fetchVideoStreamInfo(
                    itemId = spec.itemId,
                    server = spec.server.ifBlank { null },
                    mediaSourceId = spec.mediaSourceId,
                ) ?: return null
                val lrc = manifest.lyricsUrl?.let { repository.downloadSameOriginText(it) }
                rawReq.copy(
                    url = manifest.contentUrl,
                    title = rawReq.title.ifBlank { manifest.title },
                    isAudio = rawReq.isAudio || manifest.mediaType == "audio",
                    lyricsLrc = lrc,
                    headers = manifest.headers,
                    sameOriginHeaders = manifest.sameOriginHeaders,
                    streamHeaders = manifest.streamHeaders,
                    proxyFallbackUrl = manifest.proxyFallbackUrl,
                    activeRouteKind = manifest.activeRouteKind,
                    fallbackRoutes = manifest.fallbackRoutes,
                    originUrl = manifest.originUrl.ifBlank { instanceUrl.ifBlank { manifest.contentUrl } },
                    allowSelfSignedTls = repository.secretStore.allowSelfSignedTls,
                    itemId = manifest.itemId,
                    server = manifest.server.ifBlank { spec.server },
                    serverType = manifest.serverType.ifBlank { rawReq.serverType },
                    mediaSourceId = manifest.mediaSourceId ?: spec.mediaSourceId.orEmpty(),
                    playSessionId = manifest.playSessionId,
                    progressSyncMode = manifest.progressSyncMode,
                    resumePositionMs = rawReq.initialPositionMsOverride ?: manifest.resumePositionMs.takeIf { it > 0L } ?: rawReq.resumePositionMs,
                    subtitles = manifest.subtitles.map {
                        SubtitleTrackItem(it.subtitleId, it.title, it.language, it.url)
                    },
                    chapters = manifest.chapters,
                    danmakuEnabled = manifest.danmakuEnabled,
                    seriesName = manifest.seriesName,
                    seasonNumber = manifest.seasonNumber,
                    episodeNumber = manifest.episodeNumber,
                    year = manifest.year,
                    tmdbId = manifest.tmdbId,
                    fileName = manifest.fileName,
                    fileSize = manifest.fileSize,
                )
            }

            null -> null
        }
    }

    val latestAudioShuffle by rememberUpdatedState(audioShuffleEnabled)
    val latestAudioRepeat by rememberUpdatedState(audioRepeatMode)
    val latestBgAudioReq by rememberUpdatedState(bgAudioRequest)
    val latestActivePlayerReq by rememberUpdatedState(activePlayerRequest)
    val latestPendingCellularReq by rememberUpdatedState(pendingCellularRequest)

    // 前向声明供监听器与队列控制复用
    var startPlaybackInternalRef: ((MediaPlaybackRequest, Boolean) -> Unit)? = null

    fun advanceAudioTrack(forward: Boolean, autoEnded: Boolean = false) {
        val cur = latestBgAudioReq ?: return
        val queue = cur.queue
        val player = bgAudioPlayer

        if (!forward && player != null && player.currentPosition > 3_000L) {
            player.seekTo(0L)
            return
        }
        if (autoEnded && latestAudioRepeat == Player.REPEAT_MODE_ONE && player != null) {
            player.seekTo(0L)
            player.play()
            return
        }
        if (queue.size <= 1) {
            if (autoEnded && latestAudioRepeat == Player.REPEAT_MODE_ALL && player != null) {
                player.seekTo(0L)
                player.play()
            }
            return
        }

        scope.launch {
            val maxTries = minOf(queue.size, 6)
            var candidateIdx = cur.queueIndex
            for (attempt in 0 until maxTries) {
                candidateIdx = when {
                    latestAudioShuffle && queue.size > 1 -> {
                        val others = queue.indices.filter { it != candidateIdx }
                        others.random(Random.Default)
                    }
                    forward -> {
                        val next = candidateIdx + 1
                        if (next >= queue.size) {
                            if (!autoEnded || latestAudioRepeat == Player.REPEAT_MODE_ALL) 0 else return@launch
                        } else {
                            next
                        }
                    }
                    else -> (candidateIdx - 1 + queue.size) % queue.size
                }

                val nextCandidate = queue[candidateIdx].copy(queue = queue, queueIndex = candidateIdx)
                val resolved = resolvePlayableRequest(nextCandidate)
                if (resolved != null) {
                    val keepFullscreen = latestActivePlayerReq?.isAudio == true
                    startPlaybackInternalRef?.invoke(resolved, keepFullscreen)
                    return@launch
                }
            }
            snackbarHostState.showSnackbar(strings.text("队列中后续曲目暂未在媒体服务器中找到音频流"))
        }
    }

    fun attachAudioMediaSession(player: ExoPlayer, req: MediaPlaybackRequest) {
        PlaybackServiceBridge.attachActivePlayer(
            context = context,
            exoPlayer = player,
            canSkipPrevious = { true },
            canSkipNext = { req.queue.size > 1 || latestAudioRepeat != Player.REPEAT_MODE_OFF },
            onSkipPrevious = { advanceAudioTrack(forward = false, autoEnded = false) },
            onSkipNext = { advanceAudioTrack(forward = true, autoEnded = false) },
        )
    }

    fun syncEnrichedAudioMetadata(enriched: MediaPlaybackRequest) {
        if (bgAudioRequest?.url == enriched.url) {
            bgAudioRequest = enriched
            val player = bgAudioPlayer
            val curItem = player?.currentMediaItem
            if (player != null && curItem != null && player.currentMediaItemIndex >= 0) {
                val metaBuilder = curItem.mediaMetadata.buildUpon()
                    .setTitle(enriched.title)
                    .setDisplayTitle(enriched.title)
                if (enriched.subtitle.isNotBlank()) {
                    metaBuilder.setArtist(enriched.subtitle)
                    metaBuilder.setSubtitle(enriched.subtitle)
                }
                if (enriched.albumTitle.isNotBlank()) {
                    metaBuilder.setAlbumTitle(enriched.albumTitle)
                }
                enriched.artworkBytes?.takeIf { it.isNotEmpty() }?.let { bytes ->
                    metaBuilder.setArtworkData(bytes, androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                }
                enriched.artworkUrl?.takeIf { it.isNotBlank() }?.let { art ->
                    metaBuilder.setArtworkUri(android.net.Uri.parse(art))
                }
                val updatedItem = curItem.buildUpon().setMediaMetadata(metaBuilder.build()).build()
                runCatching { player.replaceMediaItem(player.currentMediaItemIndex, updatedItem) }
            }
        }
        if (activePlayerRequest?.url == enriched.url) {
            activePlayerRequest = enriched
        }
    }

    /** 所有播放入口统一应用外播偏好；明确回退内播时跳过外播，避免循环唤起。 */
    fun executeStartPlayback(
        rawReq: MediaPlaybackRequest,
        expandOverlay: Boolean = true,
        allowExternalPlayer: Boolean = true,
    ) {
        scope.launch {
            val startingAuth = repository.session.value as? SessionState.Authenticated
            val req = runCatching { resolvePlayableRequest(rawReq) }.getOrElse { error ->
                rawReq.blurayMainPlayback?.close()
                if (error is kotlinx.coroutines.CancellationException) throw error
                null
            }
            if (req == null) {
                rawReq.blurayMainPlayback?.close()
                snackbarHostState.showSnackbar(strings.text("暂无法解析「%@」的可播放流", "${rawReq.title}"))
                return@launch
            }
            // 异步解析期间可能已登出或切换账号，不得再把旧凭据交给新的外播会话。
            val currentAuth = repository.session.value as? SessionState.Authenticated
            if (req.isSessionBound && (currentAuth == null ||
                    currentAuth.serverUrl != startingAuth?.serverUrl || currentAuth.token != startingAuth.token)
            ) {
                req.blurayMainPlayback?.close()
                return@launch
            }
            if (allowExternalPlayer && req.blurayMainPlayback == null && ExternalPlayerLauncher.shouldLaunchExternally(
                    req, PlaybackPreferencesStore(context).defaultExternalPlayer,
                )
            ) {
                pendingExternalRequest = req
                return@launch
            }
            try {
            ExternalPlaybackService.stop(context)
            if (req.isAudio) {
                val prevReq = bgAudioRequest
                val prevPlayer = bgAudioPlayer
                if (prevReq?.url != req.url || prevPlayer == null) {
                    val instanceUrl = currentActiveInstanceUrl()
                    if (prevPlayer != null && prevReq != null) {
                        val prevPos = prevPlayer.currentPosition.coerceAtLeast(0L)
                        val prevDur = prevPlayer.duration.coerceAtLeast(0L)
                        localHistoryStore.recordPlaybackProgress(instanceUrl, prevReq.server, prevReq.localResumeId, prevPos, prevDur)
                        dispatchAudioSync(prevReq, "stop", prevPos, prevDur, isPaused = true)
                        PlaybackServiceBridge.detachIfMatching(prevPlayer)
                        prevPlayer.release()
                        deleteTempFileIfUnused(prevReq.tempFilePath, keepPaths = setOf(req.tempFilePath))
                    }
                    bgAudioSyncTracker = PlaybackSyncSessionTracker(req.playSessionId.orEmpty())
                    bgAudioStartedSent = false
                    val savedMs = localHistoryStore.readResumePositionMs(instanceUrl, req.server, req.localResumeId)
                    val bestMs = LocalPlaybackHistoryStore.resolveBestResumeMs(savedMs, req.resumePositionMs)
                    val player = buildConfiguredExoPlayer(context, req, resumePositionOverrideMs = bestMs).apply {
                        shuffleModeEnabled = audioShuffleEnabled
                        repeatMode = if (audioRepeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    }
                    player.addListener(object : Player.Listener {
                        override fun onPositionDiscontinuity(
                            oldPosition: Player.PositionInfo,
                            newPosition: Player.PositionInfo,
                            reason: Int,
                        ) {
                            if (reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) {
                                val curReq = latestBgAudioReq ?: req
                                dispatchAudioSync(
                                    req = curReq,
                                    trigger = "seek",
                                    posMs = newPosition.positionMs.coerceAtLeast(0L),
                                    durMs = player.duration.coerceAtLeast(0L),
                                    isPaused = !player.isPlaying,
                                )
                            }
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            bgAudioPlaying = isPlaying
                            val curReq = latestBgAudioReq ?: req
                            val pos = player.currentPosition.coerceAtLeast(0L)
                            val dur = player.duration.coerceAtLeast(0L)
                            localHistoryStore.recordPlaybackProgress(currentActiveInstanceUrl(), curReq.server, curReq.localResumeId, pos, dur)
                            val trigger = when {
                                isPlaying && !bgAudioStartedSent -> "start"
                                isPlaying -> "resume"
                                else -> "pause"
                            }
                            dispatchAudioSync(
                                req = curReq,
                                trigger = trigger,
                                posMs = pos,
                                durMs = dur,
                                isPaused = !isPlaying,
                            )
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_ENDED) {
                                val curReq = latestBgAudioReq ?: req
                                localHistoryStore.clearResumePosition(currentActiveInstanceUrl(), curReq.server, curReq.localResumeId)
                                val dur = player.duration.coerceAtLeast(0L)
                                dispatchAudioSync(
                                    req = curReq,
                                    trigger = "finish",
                                    posMs = dur,
                                    durMs = dur,
                                    isPaused = true,
                                )
                                advanceAudioTrack(forward = true, autoEnded = true)
                            }
                        }
                    })
                    bgAudioPlayer = player
                    bgAudioRequest = req
                    bgAudioPlaying = true
                    attachAudioMediaSession(player, req)
                    if (EmbeddedAudioMetadataFetcher.needsExtraction(req)) {
                        scope.launch {
                            val extracted = EmbeddedAudioMetadataFetcher.fetchEmbeddedMetadata(context, req)
                            if (extracted != null && bgAudioRequest?.url == req.url) {
                                val latest = bgAudioRequest ?: req
                                syncEnrichedAudioMetadata(EmbeddedAudioMetadataFetcher.applyToRequest(latest, extracted))
                            }
                        }
                    }
                } else {
                    prevPlayer.playWhenReady = true
                    bgAudioRequest = req
                    attachAudioMediaSession(prevPlayer, req)
                }
                if (expandOverlay) {
                    val prevOverlay = activePlayerRequest
                    activePlayerRequest = req
                    if (prevOverlay != null && !prevOverlay.isAudio) {
                        deleteTempFileIfUnused(prevOverlay.tempFilePath, keepPaths = setOf(req.tempFilePath))
                    }
                } else if (activePlayerRequest?.isAudio == true) {
                    activePlayerRequest = req
                }
            } else {
                bgAudioPlayer?.pause()
                val prevOverlay = activePlayerRequest
                activePlayerRequest = req
                if (prevOverlay != null && prevOverlay.tempFilePath != req.tempFilePath) {
                    deleteTempFileIfUnused(prevOverlay.tempFilePath, keepPaths = setOf(req.tempFilePath, bgAudioRequest?.tempFilePath))
                }
            }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                snackbarHostState.showSnackbar(moviePilotCoreText("无法启动播放「%@」：%@", req.title, e.message ?: moviePilotCoreText("播放器初始化失败")))
            } finally {
                if (activePlayerRequest?.blurayMainPlayback !== req.blurayMainPlayback) req.blurayMainPlayback?.close()
            }
        }
    }

    startPlaybackInternalRef = { nextReq, expand -> executeStartPlayback(nextReq, expandOverlay = expand) }

    /** 先统一确认移动网络流量，再进入全局内外部播放分流。 */
    fun startPlayback(req: MediaPlaybackRequest) {
        val isLocalDisc = req.blurayMainPlayback != null && !req.isSessionBound
        val isRemoteStream = !isLocalDisc && (req.url.startsWith("http://", ignoreCase = true) ||
            req.url.startsWith("https://", ignoreCase = true) ||
            req.lazySpec != null)
        val prefs = PlaybackPreferencesStore(context)
        if (isRemoteStream && prefs.cellularWarn && !cellularConfirmedInSession && isMeteredCellularOnly(context)) {
            pendingCellularRequest?.blurayMainPlayback?.close()
            pendingCellularRequest = req
            return
        }
        executeStartPlayback(req, expandOverlay = true)
    }

    // 根壳层 1 秒音频状态机心跳（覆盖播放中 10s 心跳、暂停 12s 保活与 15 分钟暂停自动释放，全屏/迷你条/后台均不中断）
    LaunchedEffect(bgAudioPlayer, bgAudioRequest) {
        val player = bgAudioPlayer ?: return@LaunchedEffect
        val req = bgAudioRequest ?: return@LaunchedEffect
        var tick = 0
        while (true) {
            delay(1_000L)
            tick++
            val pos = player.currentPosition.coerceAtLeast(0L)
            val dur = player.duration.coerceAtLeast(0L)
            val playing = player.isPlaying
            if (dur > 1_000L) {
                if (tick % 10 == 0) {
                    localHistoryStore.recordPlaybackProgress(activeInstanceUrl, req.server, req.localResumeId, pos, dur)
                }
                dispatchAudioSync(
                    req = req,
                    trigger = "tick",
                    posMs = pos,
                    durMs = dur,
                    isPaused = !playing,
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            latestPendingCellularReq?.blurayMainPlayback?.close()
            latestActivePlayerReq?.blurayMainPlayback?.close()
            releaseBackgroundAudio(reportStopped = true)
            PlaybackServiceBridge.releaseAll()
        }
    }

    // 监听从已认证态退出（含 401 自动登出）：终止会话绑定播放，保留本机离线播放，并清理导航栈与隔离插件 WebView 会话
    var wasAuthenticated by remember { mutableStateOf(session is SessionState.Authenticated) }
    LaunchedEffect(session is SessionState.Authenticated) {
        val nowAuth = session is SessionState.Authenticated
        if (wasAuthenticated && !nowAuth) {
            stopSessionBoundPlayback()
            clearAllNavigationAndWebSession()
        }
        wasAuthenticated = nowAuth
    }

    // Android 系统 Back 返回键 / 边缘侧滑统一接管
    val canHandleBack = activePlayerRequest != null ||
        activeMedalShowcase != null ||
        isSwitchingServer ||
        (session is SessionState.Authenticated && (activeStack.isNotEmpty() || selectedTab != MainTab.Discover))

    BackHandler(enabled = canHandleBack) {
        when {
            activePlayerRequest != null -> {
                val cur = activePlayerRequest!!
                val keepMini = PlaybackPreferencesStore(context).keepMusicMiniBar
                if (cur.isAudio && keepMini) {
                    activePlayerRequest = null
                } else {
                    if (cur.isAudio) releaseBackgroundAudio()
                    else deleteTempFileIfUnused(cur.tempFilePath, keepPaths = setOf(bgAudioRequest?.tempFilePath))
                    activePlayerRequest = null
                }
            }
            activeMedalShowcase != null -> activeMedalShowcase = null
            isSwitchingServer -> {
                languages.cancelPending()
                isSwitchingServer = false
            }
            activeStack.isNotEmpty() -> popRoute()
            selectedTab != MainTab.Discover -> selectedTabId = MainTab.Discover.id
        }
    }

    // 鉴权就绪后拉取权威用户信息（真实头像）、预热图片代理 Cookie，并在管理员实例允许时执行匿名版本统计上报
    val authKey = (session as? SessionState.Authenticated)?.let { "${it.serverUrl}|${it.token.takeLast(8)}" }
    val systemNotifPrefs = remember(context) { SystemNotificationPreferencesStore(context) }
    val keepAlivePrefs = remember(context) { AndroidKeepAlivePreferencesStore(context) }
    var notifPermissionGrantVersion by remember { mutableIntStateOf(0) }
    val postNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        systemNotifPrefs.markPermissionPrompted()
        if (granted) {
            notifPermissionGrantVersion++
        }
    }

    LaunchedEffect(authKey, systemNotifPrefs.systemBarNotificationsEnabled) {
        if (
            authKey != null &&
            systemNotifPrefs.systemBarNotificationsEnabled &&
            !systemNotifPrefs.hasPromptedPermission
        ) {
            systemNotifPrefs.markPermissionPrompted()
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                postNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val notificationLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val notificationSession by repository.notificationSyncSession.collectAsState()
    LaunchedEffect(
        notificationSession,
        systemNotifPrefs.systemBarNotificationsEnabled,
        systemNotifPrefs.includeSystemNotifications,
        keepAlivePrefs.backgroundKeepAliveEnabled,
        notifPermissionGrantVersion,
        notificationLifecycleOwner,
    ) {
        val shouldSync = notificationSession != null &&
            systemNotifPrefs.systemBarNotificationsEnabled &&
            systemNotifPrefs.includeSystemNotifications
        AndroidNotificationSyncManager.syncBackgroundWork(context, enabled = shouldSync)
        if (!shouldSync || !keepAlivePrefs.backgroundKeepAliveEnabled) {
            MoviePilotKeepAliveService.stopIfRunning(context)
            if (!shouldSync) return@LaunchedEffect
        }
        // Activity STARTED（用户可见，含画中画/半透明遮挡）时前台拉取；真正退到后台后自动暂停，
        // 由保活服务接管后台轮询，未开启开关时仅保留 WorkManager 低频兜底。
        notificationLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // 必须在用户可见时预启动前台服务，避免 Android 12+ 的后台启动限制。
            // 服务在前台暂停自己的轮询，回到后台后才接管，不承诺绕过系统冻结或杀进程。
            MoviePilotKeepAliveService.startIfEnabled(context)
            while (true) {
                try {
                    AndroidNotificationSyncManager.pollAndPostOnce(context, repository)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // 单轮网络失败不终止后续 30 秒同步。
                }
                delay(30_000L)
            }
        }
    }

    var lastUsageLookupEpochMs by remember { mutableStateOf(0L) }
    suspend fun reportUsageIfAdmin(forceLookup: Boolean = false) {
        val latestAuth = repository.session.value as? SessionState.Authenticated ?: return
        if (!latestAuth.permissions.admin) return
        val nowMs = System.currentTimeMillis()
        if (!forceLookup && nowMs - lastUsageLookupEpochMs < 60_000L) return
        val appVersion = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() }.orEmpty()
        if (appVersion.isEmpty()) return
        lastUsageLookupEpochMs = nowMs
        runCatching {
            val cfg = repository.fetchUsageReportingConfig()
            if (cfg != null && cfg.first) {
                AppUsageReporter.forContext(context).report(
                    enabled = true,
                    host = cfg.second,
                    version = appVersion,
                )
            }
        }
    }

    // 同实例重新认证也需要预热；令牌相同或后缀碰撞不能复用旧会话的异步任务。
    LaunchedEffect(notificationSession) {
        if (notificationSession != null) {
            repository.hydrateAuthenticatedSession()
            reportUsageIfAdmin(forceLookup = true)
        }
    }

    // 回到前台时同步全局用户策略并按需补报匿名版本统计（成功态仍由 24h 节流保护）
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, authKey) {
        if (authKey == null) return@DisposableEffect onDispose {}
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    reportUsageIfAdmin(forceLookup = false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 处理未登录也可直放的本地/外部音视频打开请求（仅消费外部媒体，不误清待登录重放的 DeepLink）
    LaunchedEffect(incomingExternalMedia) {
        if (incomingExternalMedia != null) {
            startPlayback(incomingExternalMedia)
            onConsumeExternalMedia()
        }
    }

    // 处理经 Rust 解析的 moviepilot:// 深度链接；未登录时保留业务 DeepLink，待登录完成后自动重放
    LaunchedEffect(incomingDeepLink, authKey) {
        if (!incomingDeepLink.isNullOrBlank()) {
            val rawUri = runCatching { Uri.parse(incomingDeepLink) }.getOrNull()
            val queryTitleHint = rawUri?.getQueryParameter("title")?.takeIf { it.isNotBlank() }
            val parsedJson = RustCoreBridge.parseDeepLink(incomingDeepLink)
            val obj = parsedJson?.takeIf { it.isNotBlank() }?.let {
                runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull()
            }
            val kind = obj?.get("kind")?.jsonPrimitive?.content

            if (kind == "playDirect") {
                activeMedalShowcase = null
                val url = obj["direct_url"]?.jsonPrimitive?.content.orEmpty()
                if (url.isNotBlank()) {
                    startPlayback(
                        MediaPlaybackRequest(
                            url = url,
                            title = obj["title"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() }
                                ?: queryTitleHint
                                ?: moviePilotCoreText("外部直链播放"),
                            isAudio = obj["media_kind"]?.jsonPrimitive?.content == "audio",
                            isSessionBound = false,
                        ),
                    )
                }
                onConsumeDeepLink()
                return@LaunchedEffect
            }

            // 其余业务路由与媒体库/存储深链播放需等待会话进入 Authenticated 后再执行
            val activeSession = session as? SessionState.Authenticated ?: return@LaunchedEffect
            if (!AndroidPushProvider.matchesServerOrigin(incomingDeepLinkOrigin, activeSession.serverUrl)) {
                snackbarHostState.showSnackbar(strings.text("这条通知属于其他实例或账号，请切换服务后查看消息中心"))
                onConsumeDeepLink()
                return@LaunchedEffect
            }

            if (isSwitchingServer) {
                languages.cancelPending()
                isSwitchingServer = false
            }
            activeMedalShowcase = null
            if (obj != null) {
                when (kind) {
                    "playMediaServerItem" -> {
                        val itemId = obj["item_id"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() }.orEmpty()
                        val server = obj["server"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() }
                        if (itemId.isNotBlank()) {
                            val manifest = repository.fetchVideoStreamInfo(itemId, server)
                            if (manifest != null) {
                                val lrc = manifest.lyricsUrl?.let { repository.downloadSameOriginText(it) }
                                startPlayback(
                                    MediaPlaybackRequest(
                                        url = manifest.contentUrl,
                                        title = manifest.title.ifBlank { queryTitleHint ?: moviePilotCoreText("媒体库播放") },
                                        subtitle = manifest.server.ifBlank { server.orEmpty() },
                                        isAudio = manifest.mediaType == "audio",
                                        lyricsLrc = lrc,
                                        headers = manifest.headers,
                                        sameOriginHeaders = manifest.sameOriginHeaders,
                                        streamHeaders = manifest.streamHeaders,
                                        proxyFallbackUrl = manifest.proxyFallbackUrl,
                                        activeRouteKind = manifest.activeRouteKind,
                                        fallbackRoutes = manifest.fallbackRoutes,
                                        originUrl = manifest.originUrl,
                                        itemId = manifest.itemId,
                                        server = manifest.server.ifBlank { server.orEmpty() },
                                        serverType = manifest.serverType,
                                        mediaSourceId = manifest.mediaSourceId.orEmpty(),
                                        playSessionId = manifest.playSessionId,
                                        progressSyncMode = manifest.progressSyncMode,
                                        resumePositionMs = manifest.resumePositionMs,
                                        subtitles = manifest.subtitles.map {
                                            SubtitleTrackItem(it.subtitleId, it.title, it.language, it.url)
                                        },
                                        isSessionBound = true,
                                        chapters = manifest.chapters,
                                        danmakuEnabled = manifest.danmakuEnabled,
                                        seriesName = manifest.seriesName,
                                        seasonNumber = manifest.seasonNumber,
                                        episodeNumber = manifest.episodeNumber,
                                        year = manifest.year,
                                        tmdbId = manifest.tmdbId,
                                        fileName = manifest.fileName,
                                        fileSize = manifest.fileSize,
                                    ),
                                )
                            } else {
                                snackbarHostState.showSnackbar(strings.text("无法拉取媒体服务器条目（%@）播放流", "${itemId}"))
                            }
                        }
                    }

                    "playStorageFile" -> {
                        val storage = obj["storage"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() } ?: "local"
                        val path = obj["path"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() }.orEmpty()
                        if (path.isNotBlank()) {
                            val fileName = path.substringAfterLast('/').ifBlank { queryTitleHint ?: moviePilotCoreText("存储媒体") }
                            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]"), "_")
                            val cacheDir = File(context.cacheDir, "mp_storage_playback").apply { mkdirs() }
                            val destFile = File(cacheDir, "${java.util.UUID.randomUUID()}_$safeName")
                            val resolved = repository.resolveStoragePlayback(storage, path, destFile)
                            currentCoroutineContext().ensureActive()
                            if (resolved != null) {
                                val lrc = resolved.lyricsUrl?.let { repository.downloadSameOriginText(it) }
                                currentCoroutineContext().ensureActive()
                                startPlayback(
                                    MediaPlaybackRequest(
                                        url = resolved.url,
                                        title = queryTitleHint ?: fileName.substringBeforeLast('.').ifBlank { fileName },
                                        subtitle = "$storage · $path",
                                        isAudio = resolved.isAudio,
                                        lyricsLrc = lrc,
                                        headers = resolved.headers,
                                        sameOriginHeaders = resolved.sameOriginHeaders,
                                        streamHeaders = resolved.streamHeaders,
                                        originUrl = resolved.originUrl,
                                        proxyFallbackUrl = resolved.proxyFallbackUrl,
                                        activeRouteKind = resolved.activeRouteKind,
                                        fallbackRoutes = resolved.fallbackRoutes,
                                        itemId = resolved.itemId,
                                        isSessionBound = !resolved.isStrmDirect,
                                        tempFilePath = resolved.tempFilePath,
                                    ),
                                )
                            } else {
                                snackbarHostState.showSnackbar(strings.text("无法从存储（%@）拉取媒体文件", "${storage}"))
                            }
                        }
                    }

                    "discover" -> pushRoute(AppRoute.TabRoot, MainTab.Discover)
                    "explore" -> {
                        val src = obj["source"]?.jsonPrimitive?.content?.takeIf { it != "null" && it.isNotBlank() } ?: "tmdb_movies"
                        pushRoute(AppRoute.Explore(src), MainTab.Discover)
                    }
                    "dashboard" -> pushRoute(AppRoute.TabRoot, MainTab.Dashboard)
                    // 精简版已移除「更多」Tab：旧深链落到「我的」（音乐与设置入口在此）
                    "workspace", "more" -> pushRoute(AppRoute.TabRoot, MainTab.Dashboard)
                    "messages" -> pushRoute(AppRoute.Messages, MainTab.Dashboard)
                    "settings" -> {
                        val sub = obj["sub"]?.jsonPrimitive?.content?.takeIf { it != "null" }
                        clearTabStack(MainTab.Dashboard)
                        pushRoute(AppRoute.SettingsHub, MainTab.Dashboard)
                        val target = when (sub) {
                            "mediaservers" -> AppRoute.MediaServersSettings
                            "mediaserver-bindings", "account-bindings" -> AppRoute.MediaServerAccountBindings
                            "playback" -> AppRoute.PlaybackSettings
                            "appearance" -> AppRoute.Appearance
                            else -> null
                        }
                        if (target != null) pushRoute(target, MainTab.Dashboard)
                    }
                    "playbackSettings" -> pushRoute(AppRoute.PlaybackSettings, MainTab.Dashboard)
                    "search" -> pushRoute(
                        AppRoute.GlobalSearch(
                            query = obj["query"]?.jsonPrimitive?.content?.takeIf { it != "null" }.orEmpty(),
                            kind = obj["search_kind"]?.jsonPrimitive?.content?.takeIf { it != "null" } ?: "media",
                        ),
                    )
                    "subscriptions" -> {
                        val cat = obj["category"]?.jsonPrimitive?.content?.takeIf { it != "null" }
                        if (cat == null) {
                            pushRoute(AppRoute.TabRoot, MainTab.Subscribe)
                        } else {
                            pushRoute(AppRoute.Subscriptions(cat), MainTab.Subscribe)
                        }
                    }
                    "music" -> pushRoute(AppRoute.Music, MainTab.Discover)
                    "appearance" -> pushRoute(AppRoute.Appearance, MainTab.Dashboard)
                    "mediaDetail" -> pushRoute(
                        AppRoute.MediaDetail(
                            MediaCardItem(
                                title = moviePilotCoreText("媒体详情 #%@", obj["media_id"]?.jsonPrimitive?.content.orEmpty()),
                                source = obj["source"]?.jsonPrimitive?.content ?: "themoviedb",
                                mediaId = obj["media_id"]?.jsonPrimitive?.content,
                                type = obj["media_type"]?.jsonPrimitive?.content ?: "电影",
                            ),
                        ),
                    )
                }
            }
            onConsumeDeepLink()
        }
    }

    val authSession = session as? SessionState.Authenticated
    val isTopLevelTab = currentRoute == AppRoute.TabRoot
    val showWideRail = isWideCanvas && authSession != null && !isSwitchingServer && activeMedalShowcase == null && activePlayerRequest == null && !isInPipMode
    val showBottomNav = authSession != null && !isSwitchingServer && isTopLevelTab && !isWideCanvas && activeMedalShowcase == null && activePlayerRequest == null && !isInPipMode
    LaunchedEffect(musicFeatureEnabled) {
        if (!musicFeatureEnabled) {
            tabStacks.keys.toList().forEach { tab ->
                val kept = tabStacks[tab].orEmpty().filterNot { isMusicRoute(it.route) }
                tabStacks[tab] = kept
            }
            if (bgAudioRequest?.isSessionBound == true) releaseBackgroundAudio(reportStopped = false)
            if (activePlayerRequest?.let { it.isSessionBound && it.isAudio } == true) activePlayerRequest = null
        }
    }
    // 进入媒体库即预热 SMB 连通性，详情页的蓝光判定可直接命中缓存。
    LaunchedEffect(currentRoute is AppRoute.MediaServerLibrary) {
        if (currentRoute is AppRoute.MediaServerLibrary) {
            runCatching {
                LocalSmbRuntime.initialize(context)
                LocalBlurayResolver.warmReachability()
            }
        }
    }
    val showMiniMusicBar = (musicFeatureEnabled || bgAudioRequest?.isSessionBound == false) && bgAudioRequest != null && !isSwitchingServer && activeMedalShowcase == null && activePlayerRequest == null && !isInPipMode

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomOverlayInset = when {
        showBottomNav && showMiniMusicBar -> 154.dp + navBarBottom
        showBottomNav -> 88.dp + navBarBottom
        showMiniMusicBar -> 78.dp + navBarBottom
        else -> 12.dp + navBarBottom
    }

    CompositionLocalProvider(
        LocalSnackbarHostState provides snackbarHostState,
        LocalBottomOverlayInset provides bottomOverlayInset,
        LocalMediaZoomController provides mediaZoomController,
        LocalPetPageKey provides currentStateKey,
        LocalNativeAppLanguage provides currentLanguage,
        LocalNativeAppLanguageSelection provides { language ->
            val instanceId = localeInstanceId.takeUnless { isChoosingServer }
            languages.select(language, instanceId)
            if (instanceId != null) repository.transport.setRequestLanguage(language.tag)
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                // 1. 宽屏（>= 600dp）常驻左侧 NavigationRail
                if (showWideRail) {
                    val authed = authSession!!
                    FloatingNavigationRail(
                        selectedTab = selectedTab,
                        onTabClick = { onTabBarClick(it) },
                        onSearchClick = { pushRoute(AppRoute.GlobalSearch()) },
                        userAvatarUrl = repository.resolveImageUrl(authed.identity.avatar),
                        userInitial = authed.identity.name.ifBlank { "M" },
                    )
                }

                // 2. 主内容与底部浮层区域
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            WindowInsets.systemBars
                                .union(WindowInsets.displayCutout)
                                .only(if (showWideRail) WindowInsetsSides.End else WindowInsetsSides.Horizontal),
                        ),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CinematicAmbientGradient()

                        CompositionLocalProvider(LocalHazeState provides null) {
                            if (isChoosingServer) {
                                ServerConnectionScreen(
                                    savedServers = savedServers,
                                    currentServerUrl = connectedUrl,
                                    onBack = if (isSwitchingServer) ({
                                        languages.cancelPending()
                                        isSwitchingServer = false
                                    }) else null,
                                    onConnect = { rawUrl ->
                                        val normalizedRes = RustCoreBridge.normalizeAddress(rawUrl)
                                        normalizedRes.fold(
                                            onSuccess = { normalized ->
                                                val selectedID = NativeSecretStore.instanceId(normalized)
                                                if (isSwitchingServer && selectedID == localeInstanceId) {
                                                    languages.activate(selectedID)
                                                    repository.transport.setRequestLanguage(
                                                        (languages.stored(selectedID) ?: systemLanguage).tag,
                                                    )
                                                    isSwitchingServer = false
                                                    Result.success(normalized)
                                                } else {
                                                    repository.connectServer(rawUrl) {
                                                        languages.activate(selectedID)
                                                        repository.transport.setRequestLanguage(
                                                            (languages.stored(selectedID) ?: systemLanguage).tag,
                                                        )
                                                        stopSessionBoundPlayback()
                                                        clearAllNavigationAndWebSession()
                                                        isSwitchingServer = false
                                                    }
                                                }
                                            },
                                            onFailure = { Result.failure(it) },
                                        )
                                    },
                                    onSelectSaved = { entry ->
                                        val selectedID = NativeSecretStore.instanceId(entry.url)
                                        if (isSwitchingServer && selectedID == localeInstanceId) {
                                            languages.activate(selectedID)
                                            repository.transport.setRequestLanguage(
                                                (languages.stored(selectedID) ?: systemLanguage).tag,
                                            )
                                            isSwitchingServer = false
                                        } else if (repository.selectSavedServer(entry) {
                                            languages.activate(selectedID)
                                            repository.transport.setRequestLanguage(
                                                (languages.stored(selectedID) ?: systemLanguage).tag,
                                            )
                                            stopSessionBoundPlayback()
                                            clearAllNavigationAndWebSession()
                                        }) {
                                            isSwitchingServer = false
                                        } else {
                                            scope.launch { snackbarHostState.showSnackbar(strings.text("无法切换服务，本机登录状态正在恢复，请稍后重试")) }
                                        }
                                    },
                                    onDeleteSaved = { url ->
                                        if (repository.forgetServer(url)) {
                                            languages.forget(NativeSecretStore.instanceId(url))
                                            if (repository.session.value is SessionState.Unconnected) isSwitchingServer = false
                                        } else {
                                            scope.launch { snackbarHostState.showSnackbar(strings.text("无法忘记服务，本机登录状态未能安全保存，请重试")) }
                                        }
                                    },
                                    allowSelfSignedTls = allowSelfSignedTls,
                                    onToggleSelfSignedTls = { enabled ->
                                        allowSelfSignedTls = enabled
                                        repository.secretStore.allowSelfSignedTls = enabled
                                    },
                                    repository = repository,
                                )
                            } else when (val s = session) {
                                SessionState.Unconnected -> Unit

                                is SessionState.NeedsLogin -> {
                                    LoginScreen(
                                        serverUrl = s.serverUrl,
                                        initialNotice = s.notice,
                                        repository = repository,
                                        onSwitchServer = { isSwitchingServer = true },
                                        onLoginSuccess = {},
                                    )
                                }

                                is SessionState.Authenticated -> {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        // 常驻保活已访问过的 4 个一级主 Tab：未激活或处于二级页面下层时置为 unplaced（零绘制、零点击命中、零无障碍冲突），切换与返回实现 0ms 秒开
                                        visitedTabs.forEach { tab ->
                                            key(tab.id) {
                                                val isActiveRoot = isTopLevelTab && selectedTab == tab
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .remotePageFocus(
                                                            active = isActiveRoot && activePlayerRequest == null &&
                                                                activeMedalShowcase == null && !isInPipMode,
                                                        )
                                                        .layout { measurable, constraints ->
                                                            val placeable = measurable.measure(constraints)
                                                            if (isActiveRoot) {
                                                                layout(placeable.width, placeable.height) {
                                                                    placeable.placeRelative(0, 0)
                                                                }
                                                            } else {
                                                                layout(0, 0) {}
                                                            }
                                                        },
                                                ) {
                                                    saveableStateHolder.PageContent("tab_root_${tab.id}") {
                                                        when (tab) {
                                                            MainTab.Discover -> DiscoverScreen(
                                                                repository = repository,
                                                                onOpenMedia = ::openMediaSmart,
                                                                onOpenExplore = { src -> pushRoute(AppRoute.Explore(src)) },
                                                                onOpenMusic = { pushRoute(AppRoute.Music) },
                                                                onOpenMusicAlbum = { album -> pushRoute(AppRoute.MusicAlbumDetail(album)) },
                                                                onOpenMediaLibrary = { lib -> pushRoute(AppRoute.MediaServerLibrary(lib)) },
                                                                onPlayMedia = ::startPlayback,
                                                                probeBlurayReachable = { embyPath -> probeBlurayPathReachable(embyPath) },
                                                                onOpenBlurayMenu = { menuTitle, menuPoster, embyPath, itemId, server, resumeMs, chapters, embyPlaySessionId, embyMediaSourceId ->
                                                                    openBlurayMenuRoute(
                                                                        menuTitle,
                                                                        menuPoster,
                                                                        embyPath,
                                                                        itemId,
                                                                        server,
                                                                        resumeMs,
                                                                        chapters,
                                                                        embyPlaySessionId,
                                                                        embyMediaSourceId,
                                                                    )
                                                                },
                                                            )
                                                            MainTab.Subscribe -> SubscriptionsScreen(
                                                                repository = repository,
                                                                initialCategory = null,
                                                                onBack = null,
                                                                onOpenSubscribeHistory = { mtype ->
                                                                    pushRoute(AppRoute.SubscribeHistory(mtype))
                                                                },
                                                                onOpenMedia = ::openMediaSmart,
                                                                onPlayMedia = ::startPlayback,
                                                                onOpenServerItem = { itemId, server, title ->
                                                                    pushRoute(AppRoute.MediaServerDetail(itemId, server, title))
                                                                },
                                                            )
                                                            MainTab.Dashboard -> DashboardScreen(
                                                                repository = repository,
                                                                onOpenMessages = { pushRoute(AppRoute.Messages) },
                                                                onOpenMedalShowcase = { profile, key -> activeMedalShowcase = profile to key },
                                                                permissions = s.permissions,
                                                                isVisible = isActiveRoot && activePlayerRequest == null &&
                                                                    activeMedalShowcase == null && !isInPipMode,
                                                                onBackToDiscover = { selectedTabId = MainTab.Discover.id },
                                                                onOpenContinueWatching = {
                                                                    clearTabStack(MainTab.Discover)
                                                                    selectedTabId = MainTab.Discover.id
                                                                },
                                                                onOpenWatchLater = {
                                                                    clearTabStack(MainTab.Subscribe)
                                                                    selectedTabId = MainTab.Subscribe.id
                                                                },
                                                                onOpenMusic = { pushRoute(AppRoute.Music) },
                                                                onOpenAppearance = { pushRoute(AppRoute.Appearance) },
                                                                onOpenPlaybackSettings = { pushRoute(AppRoute.PlaybackSettings) },
                                                                onOpenMediaServers = { pushRoute(AppRoute.MediaServersSettings) },
                                                                onOpenSettingsHub = { pushRoute(AppRoute.SettingsHub) },
                                                                settingsContent = {
                                                                    SettingsHubScreen(
                                                                        repository = repository,
                                                                        serverUrl = s.serverUrl,
                                                                        userName = s.identity.name,
                                                                        onOpenMediaServers = { pushRoute(AppRoute.MediaServersSettings) },
                                                                        onOpenPlayback = { pushRoute(AppRoute.PlaybackSettings) },
                                                                        onOpenAppearance = { pushRoute(AppRoute.Appearance) },
                                                                        onSendTestNotification = { AndroidNotificationSyncManager.sendTestNotification(context, s.serverUrl) },
                                                                        onAutomaticAppUpdateChecksChanged = { enabled -> AndroidAppUpdateSyncManager.syncBackgroundWork(context, enabled) },
                                                                        permissions = s.permissions,
                                                                        embedded = true,
                                                                        onSwitchServer = { isSwitchingServer = true },
                                                                        onLogout = {
                                                                            if (repository.logout()) {
                                                                                stopSessionBoundPlayback()
                                                                                clearAllNavigationAndWebSession()
                                                                                LocalSmbRuntime.shutdown()
                                                                                true
                                                                            } else false
                                                                        },
                                                                    )
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        AnimatedContent(
                                            targetState = Triple(currentRoute, currentStateKey, activeStack.lastOrNull()?.searchState),
                                            transitionSpec = {
                                                val targetZoomed = !isTelevision &&
                                                    (targetState.first is AppRoute.MediaDetail || targetState.first is AppRoute.MediaServerDetail) &&
                                                    mediaZoomController.sourceForRoute(targetState.second) != null
                                                val initialZoomed = !isTelevision &&
                                                    (initialState.first is AppRoute.MediaDetail || initialState.first is AppRoute.MediaServerDetail) &&
                                                    mediaZoomController.sourceForRoute(initialState.second) != null
                                                val enteringSub = targetState.first != AppRoute.TabRoot && initialState.first == AppRoute.TabRoot
                                                val returningRoot = targetState.first == AppRoute.TabRoot && initialState.first != AppRoute.TabRoot
                                                when {
                                                    targetZoomed || initialZoomed -> EnterTransition.None togetherWith ExitTransition.None
                                                    enteringSub -> (slideInHorizontally(tween(200)) { it / 6 } + fadeIn(tween(180)))
                                                        .togetherWith(fadeOut(tween(120)))
                                                    returningRoot -> fadeIn(tween(140))
                                                        .togetherWith(slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(150)))
                                                    else -> fadeIn(tween(150)).togetherWith(fadeOut(tween(110)))
                                                }
                                            },
                                            label = "mpMainRouter",
                                        ) { (route, stateKey, routeSearchState) ->
                                            if (route == AppRoute.TabRoot) {
                                                Spacer(Modifier.fillMaxSize())
                                            } else {
                                                val zoomSource = if (!isTelevision &&
                                                    (route is AppRoute.MediaDetail || route is AppRoute.MediaServerDetail)
                                                ) {
                                                    mediaZoomController.sourceForRoute(stateKey)
                                                } else {
                                                    null
                                                }
                                                MediaZoomDismissContainer(
                                                    sourceBounds = zoomSource,
                                                    enabled = zoomSource != null,
                                                    onDismiss = ::popRoute,
                                                ) { requestRouteBack ->
                                                    CinematicAmbientGradient()
                                                    saveableStateHolder.PageContent(stateKey) {
                                                        Box(
                                                            modifier = Modifier.fillMaxSize().remotePageFocus(
                                                                active = route == currentRoute && stateKey == currentStateKey &&
                                                                    activePlayerRequest == null && activeMedalShowcase == null && !isInPipMode,
                                                            ),
                                                        ) {
                                                                    when (route) {
                                                                                AppRoute.TabRoot -> Unit

                                                                    is AppRoute.Explore -> ExploreScreen(
                                                                        repository = repository,
                                                                        initialSource = route.source,
                                                                        onBack = ::popRoute,
                                                                        onOpenMedia = ::openMediaSmart,
                                                                        onOpenMusicAlbum = { album -> pushRoute(AppRoute.MusicAlbumDetail(album)) },
                                                                        onPlayAudio = ::startPlayback,
                                                                    )

                                                                    AppRoute.SettingsHub -> SettingsHubScreen(
                                                                        repository = repository,
                                                                        serverUrl = s.serverUrl,
                                                                        userName = s.identity.name,
                                                                        onBack = ::popRoute,
                                                                        onOpenMediaServers = { pushRoute(AppRoute.MediaServersSettings) },
                                                                        onOpenPlayback = { pushRoute(AppRoute.PlaybackSettings) },
                                                                        onOpenAppearance = { pushRoute(AppRoute.Appearance) },
                                                                        onSendTestNotification = {
                                                                    AndroidNotificationSyncManager.sendTestNotification(context, s.serverUrl)
                                                                        },
                                                                        onAutomaticAppUpdateChecksChanged = { enabled ->
                                                                    AndroidAppUpdateSyncManager.syncBackgroundWork(context, enabled)
                                                                        },
                                                                        permissions = s.permissions,
                                                                        onSwitchServer = { isSwitchingServer = true },
                                                                        onLogout = {
                                                                    if (repository.logout()) {
                                                                        stopSessionBoundPlayback()
                                                                        clearAllNavigationAndWebSession()
                                                                        LocalSmbRuntime.shutdown()
                                                                        true
                                                                    } else {
                                                                        false
                                                                    }
                                                                        },
                                                                    )
                                                                    is AppRoute.GlobalSearch -> {
                                                                        GlobalSearchScreen(
                                                                            repository = repository,
                                                                            searchState = checkNotNull(routeSearchState),
                                                                            onBack = ::popRoute,
                                                                            onOpenMedia = ::openMediaSmart,
                                                                            onOpenPerson = { pushRoute(AppRoute.PersonDetail(it)) },
                                                                            onOpenMusicAlbum = { album -> pushRoute(AppRoute.MusicAlbumDetail(album)) },
                                                                            onPlayLibraryItem = ::startPlayback,
                                                                        )
                                                                    }
                                                                    is AppRoute.MediaDetail -> MediaDetailScreen(
                                                                        item = route.item,
                                                                        repository = repository,
                                                                        remoteFocusActive = route == currentRoute && stateKey == currentStateKey &&
                                                                            activePlayerRequest == null && activeMedalShowcase == null && !isInPipMode,
                                                                        onBack = requestRouteBack,
                                                                        onPlayMedia = ::startPlayback,
                                                                        onOpenPerson = { p -> pushRoute(AppRoute.PersonDetail(p)) },
                                                                        onOpenMedia = ::openMediaSmart,
                                                                        onOpenServerDetail = { itemId, server, title ->
                                                                    pushRoute(AppRoute.MediaServerDetail(itemId, server, title))
                                                                        },
                                                                        onOpenSeasonDetail = { seriesItem, season, seriesItemId, srv ->
                                                                    pushRoute(AppRoute.MediaSeasonDetail(seriesItem, season, seriesItemId, srv))
                                                                        },
                                                                    )
                                                                    is AppRoute.MediaSeasonDetail -> MediaSeasonDetailScreen(
                                                                        seriesItem = route.seriesItem,
                                                                        initialSeason = route.season,
                                                                        initialSeriesItemId = route.seriesItemId,
                                                                        initialServer = route.server,
                                                                        repository = repository,
                                                                        onBack = ::popRoute,
                                                                        onPlayMedia = ::startPlayback,
                                                                    )
                                                                    is AppRoute.MediaServerDetail -> MediaServerDetailScreen(
                                                                        itemId = route.itemId,
                                                                        server = route.server,
                                                                        fallbackTitle = route.fallbackTitle,
                                                                        fallbackPoster = route.fallbackPoster,
                                                                        repository = repository,
                                                                        remoteFocusActive = route == currentRoute && stateKey == currentStateKey &&
                                                                            activePlayerRequest == null && activeMedalShowcase == null && !isInPipMode,
                                                                        onBack = requestRouteBack,
                                                                        onPlayMedia = ::startPlayback,
                                                                        onOpenMedia = ::openMediaSmart,
                                                                        onOpenServerDetail = { itemId, server, title, poster ->
                                                                    pushRoute(AppRoute.MediaServerDetail(itemId, server, title, poster))
                                                                        },
                                                                        onOpenPerson = { p -> pushRoute(AppRoute.PersonDetail(p)) },
                                                                        onOpenBlurayMenu = { menuTitle, menuPoster, embyPath, resumeMs, chapters, embyPlaySessionId, embyMediaSourceId ->
                                                                    openBlurayMenuRoute(
                                                                        menuTitle,
                                                                        menuPoster,
                                                                        embyPath,
                                                                        route.itemId,
                                                                        route.server,
                                                                        resumeMs,
                                                                        chapters,
                                                                        embyPlaySessionId,
                                                                        embyMediaSourceId,
                                                                    )
                                                                        },
                                                                        probeBlurayReachable = { embyPath ->
                                                                    // 只验证 SMB 主机可达（3 秒级），避免不可达时等目录遍历超时。
                                                                    probeBlurayPathReachable(embyPath)
                                                                        },
                                                                        probeBlurayBdj = { embyPath ->
                                                                    // 目录盘与 ISO 都走同一套判定；ISO 通过 UDF 读 BDMV 下的 BDJO/JAR。
                                                                    // 返回 null 表示原盘路径不可访问（共享未配置/不可达），无法判定盘类型。
                                                                    val startedAt = System.currentTimeMillis()
                                                                    withContext(Dispatchers.IO) {
                                                                        val bdj = runCatching {
                                                                            LocalSmbRuntime.initialize(context)
                                                                            val target = LocalBlurayResolver.resolve(embyPath)
                                                                                ?: return@runCatching null
                                                                            val probeVfs = LocalBlurayResolver.createVfs(target)
                                                                                ?: return@runCatching null
                                                                            try {
                                                                                hasBdjFiles(probeVfs)
                                                                            } finally {
                                                                                probeVfs.close()
                                                                            }
                                                                        }.getOrNull()
                                                                        android.util.Log.i(
                                                                            "BlurayProbe",
                                                                            "bdj probe result=$bdj took=${System.currentTimeMillis() - startedAt}ms",
                                                                        )
                                                                        bdj
                                                                    }
                                                                        },
                                                                    )
                                                                    is AppRoute.BlurayMenu -> {
                                                                        val localTarget = remember(route.localSourceReference, route.discRoot, route.isoPath) {
                                                                            val ref = route.localSourceReference
                                                                            val root = route.discRoot
                                                                            if (ref.isNullOrBlank() || root.isNullOrBlank()) {
                                                                                null
                                                                            } else {
                                                                                LocalBlurayResolver.Target(
                                                                                    ref,
                                                                                    root,
                                                                                    "",
                                                                                    route.isoPath,
                                                                                )
                                                                            }
                                                                        }
                                                                        if (localTarget == null) {
                                                                            LaunchedEffect(route) { popRoute() }
                                                                        } else {
                                                                            BlurayMenuScreen(
                                                                                sourceKey = route,
                                                                                openVfs = { LocalBlurayResolver.createVfs(localTarget) },
                                                                                title = route.title,
                                                                                artworkUrl = route.poster,
                                                                                onBack = ::popRoute,
                                                                                resolveMainFeatureClip = { localVfs ->
                                                                                    LocalBlurayResolver.mainClip(localTarget, localVfs)
                                                                                },
                                                                                buildMovieRequest = { localVfs, clipName, isMenuClip ->
                                                                    withContext(Dispatchers.IO) { LocalBlurayResolver.clipUrl(localTarget, clipName, localVfs) }?.let { url ->
                                                                        val labels = if (isMenuClip) {
                                                                            LocalBlurayResolver.StreamLabels()
                                                                        } else {
                                                                            LocalBlurayResolver.streamLabels(localTarget, clipName, localVfs)
                                                                        }
                                                                        // 只有主正片才带条目身份、外挂字幕和续播；特典保持纯内嵌播放。
                                                                        val mainFeature = !isMenuClip &&
                                                                            LocalBlurayResolver.isMainFeature(localTarget, clipName, localVfs)
                                                                        android.util.Log.i(
                                                                            "BlurayMenu",
                                                                            "movie labels clip=$clipName main=$mainFeature " +
                                                                                "audio=${labels.audio} subtitle=${labels.subtitle} " +
                                                                                "resume=${route.resumePositionMs} " +
                                                                                "chapters=${route.chapters.size}",
                                                                        )
                                                                        MediaPlaybackRequest(
                                                                            url = url,
                                                                            title = route.title.ifBlank { moviePilotCoreText("蓝光原盘") },
                                                                            subtitle = strings.text("蓝光原盘"),
                                                                            artworkUrl = route.poster,
                                                                            subtitles = if (mainFeature) {
                                                                                LocalBlurayResolver.subtitles(localTarget, clipName)
                                                                            } else {
                                                                                emptyList()
                                                                            },
                                                                            audioTrackLabels = labels.audio,
                                                                            subtitleTrackLabels = labels.subtitle,
                                                                            itemId = if (mainFeature) route.itemId else "",
                                                                            server = if (mainFeature) route.server else "",
                                                                            mediaSourceId = if (mainFeature) route.embyMediaSourceId.orEmpty() else "",
                                                                            // 蓝光正片不走 stream-info，必须沿用详情页拿到的官方会话，
                                                                            // 否则后端每次进度事件都会新建会话，Emby 端无法更新续播位置。
                                                                            playSessionId = if (mainFeature) {
                                                                                route.embyPlaySessionId?.takeIf { it.isNotBlank() }
                                                                                    ?: java.util.UUID.randomUUID().toString()
                                                                            } else "",
                                                                            resumePositionMs = if (mainFeature) route.resumePositionMs else 0L,
                                                                            chapters = if (mainFeature) route.chapters else emptyList(),
                                                                            blurayMainFeature = mainFeature,
                                                                            preferDiscSubtitle = true,
                                                                            isSessionBound = false,
                                                                            isBlurayDisc = true,
                                                                        )
                                                                    }
                                                                                },
                                                                                onPlayRequest = { request ->
                                                                    startPlayback(request)
                                                                    popRoute()
                                                                                },
                                                                            )
                                                                        }
                                                                    }
                                                                    is AppRoute.PersonDetail -> PersonDetailScreen(
                                                                        seed = route.person,
                                                                        repository = repository,
                                                                        onBack = ::popRoute,
                                                                        onOpenMedia = ::openMediaSmart,
                                                                    )
                                                                    is AppRoute.MediaServerLibrary -> MediaServerLibraryScreen(
                                                                        repository = repository,
                                                                        initialLibrary = route.library,
                                                                        onBack = ::popRoute,
                                                                        onOpenMedia = ::openMediaSmart,
                                                                        onPlayMedia = ::startPlayback,
                                                                        onOpenServerDetail = { itemId, server, title, poster ->
                                                                    pushRoute(AppRoute.MediaServerDetail(itemId, server, title, poster))
                                                                        },
                                                                    )
                                                                    AppRoute.Messages -> MessagesCenterScreen(
                                                                        repository = repository,
                                                                        onBack = ::popRoute,
                                                                    )
                                                                    AppRoute.Music -> MusicDiscoveryScreen(
                                                                        onBack = ::popRoute,
                                                                        onPlayAudio = ::startPlayback,
                                                                        onOpenAlbum = { album -> pushRoute(AppRoute.MusicAlbumDetail(album)) },
                                                                        repository = repository,
                                                                    )
                                                                    is AppRoute.MusicAlbumDetail -> MusicAlbumDetailScreen(
                                                                        seed = route.album,
                                                                        repository = repository,
                                                                        onBack = ::popRoute,
                                                                        onOpenArtist = { artistId, artistName, src ->
                                                                    pushRoute(AppRoute.MusicArtistDetail(artistId, artistName, src))
                                                                        },
                                                                        onPlayAudio = ::startPlayback,
                                                                        canSubscribe = s.permissions.admin || s.permissions.subscribe,
                                                                    )
                                                                    is AppRoute.MusicArtistDetail -> MusicArtistDetailScreen(
                                                                        artistId = route.artistId,
                                                                        artistName = route.artistName,
                                                                        source = route.source,
                                                                        repository = repository,
                                                                        onBack = ::popRoute,
                                                                        onOpenAlbum = { album -> pushRoute(AppRoute.MusicAlbumDetail(album)) },
                                                                    )
                                                                    is AppRoute.Subscriptions -> SubscriptionsScreen(
                                                                        repository = repository,
                                                                        initialCategory = route.category,
                                                                        onBack = ::popRoute,
                                                                        onOpenSubscribeHistory = { mtype ->
                                                                    pushRoute(AppRoute.SubscribeHistory(mtype))
                                                                        },
                                                                        onOpenMedia = ::openMediaSmart,
                                                                        onPlayMedia = ::startPlayback,
                                                                        onOpenServerItem = { itemId, server, title ->
                                                                    pushRoute(AppRoute.MediaServerDetail(itemId, server, title))
                                                                        },
                                                                    )
                                                                    is AppRoute.SubscribeHistory -> SubscribeHistoryScreen(
                                                                        repository = repository,
                                                                        initialType = route.initialType,
                                                                        onBack = ::popRoute,
                                                                        onOpenMedia = ::openMediaSmart,
                                                                    )
                                                                    AppRoute.MediaServersSettings -> MediaServersSettingsScreen(repository, onBack = ::popRoute)
                                                                    AppRoute.MediaServerAccountBindings -> MediaServerAccountBindingsScreen(repository, onBack = ::popRoute)
                                                                    AppRoute.PlaybackSettings -> PlaybackPreferencesScreen(
                                                                        repository = repository,
                                                                        onBack = ::popRoute,
                                                                        onOpenSubtitleFonts = {
                                                                            pushRoute(AppRoute.SubtitleFonts)
                                                                        },
                                                                        onOpenPlaybackInfo = {
                                                                            pushRoute(AppRoute.PlaybackInfoSettings)
                                                                        },
                                                                    )
                                                                    AppRoute.PlaybackInfoSettings -> PlaybackInfoPreferencesScreen(onBack = ::popRoute)
                                                                    AppRoute.SubtitleFonts -> SubtitleFontsScreen(onBack = ::popRoute)
                                                                    AppRoute.Appearance -> AppearanceSettingsScreen(onBack = ::popRoute)
                                                                        }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. 底部悬浮区域：迷你音乐播控条（PiP 小窗模式下自动隐藏）+ 手机态 4+1 磨砂玻璃胶囊底栏
                    if (showMiniMusicBar || showBottomNav) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (showMiniMusicBar) {
                                bgAudioRequest?.let { req ->
                                    FloatingMiniMusicBar(
                                        request = req,
                                        isPlaying = bgAudioPlaying,
                                        onTogglePlay = {
                                            bgAudioPlayer?.let { p ->
                                                if (p.isPlaying) p.pause() else p.play()
                                            }
                                        },
                                        onNext = {
                                            advanceAudioTrack(forward = true, autoEnded = false)
                                        },
                                        onExpand = { activePlayerRequest = req },
                                        onClose = { releaseBackgroundAudio() },
                                        modifier = Modifier
                                            .widthIn(max = 560.dp)
                                            .then(
                                                if (!showBottomNav) Modifier.navigationBarsPadding().padding(bottom = 10.dp) else Modifier,
                                            ),
                                    )
                                    if (showBottomNav) Spacer(Modifier.height(2.dp))
                                }
                            }

                            if (showBottomNav) {
                                val authed = authSession!!
                                MoviePilotBottomNavigationBar(
                                    selectedTab = selectedTab,
                                    onTabClick = { onTabBarClick(it) },
                                    onSearchClick = { pushRoute(AppRoute.GlobalSearch()) },
                                    userAvatarUrl = repository.resolveImageUrl(authed.identity.avatar),
                                    userInitial = authed.identity.name.ifBlank { "M" },
                                )
                            }
                        }
                    }

                    // 5. Android Material 3 全局非阻塞 Snackbar 宿主
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 560.dp)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = bottomOverlayInset + 8.dp,
                            ),
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(18.dp),
                            containerColor = colors.surfaceContainerHigh,
                            contentColor = colors.textPrimary,
                            actionColor = colors.accent,
                        )
                    }
                }
            }

            // 6. 全屏 OpenGL ES 3D 社区勋章互动舞台
            activeMedalShowcase?.let { (profile, initialKey) ->
                NativeCommunityMedalShowcaseOverlay(
                    profile = profile,
                    initialKey = initialKey,
                    onDismiss = { activeMedalShowcase = null },
                    onRefreshProfile = {
                        repository.fetchCommunityProfileJson(refresh = true)?.let { raw ->
                            runCatching { medalJson.decodeFromString<CommunityProfile>(raw) }.getOrNull()
                        }
                    },
                )
            }

            // 7. 全屏原生音视频播放器覆盖层（音频复用根壳共享 ExoPlayer；视频独立释放并在退出后恢复后台音频会话）
            activePlayerRequest?.let { req ->
                NativeMediaPlayerOverlay(
                    request = req,
                    sharedPlayer = if (req.isAudio && bgAudioRequest?.url == req.url) bgAudioPlayer else null,
                    instanceUrl = activeInstanceUrl,
                    audioShuffleEnabled = audioShuffleEnabled,
                    audioRepeatMode = audioRepeatMode,
                    onUpdateAudioShuffle = { audioShuffleEnabled = it },
                    onUpdateAudioRepeatMode = { audioRepeatMode = it },
                    onAudioSkipPrevious = { advanceAudioTrack(forward = false, autoEnded = false) },
                    onAudioSkipNext = { advanceAudioTrack(forward = true, autoEnded = false) },
                    onClose = {
                        if (req.isAudio) {
                            releaseBackgroundAudio()
                        } else {
                            deleteTempFileIfUnused(req.tempFilePath, keepPaths = setOf(bgAudioRequest?.tempFilePath))
                            val resumeBgPlayer = bgAudioPlayer
                            val resumeBgReq = bgAudioRequest
                            if (resumeBgPlayer != null && resumeBgReq != null) {
                                attachAudioMediaSession(resumeBgPlayer, resumeBgReq)
                            }
                        }
                        activePlayerRequest = null
                    },
                    onMinimizeToMiniBar = if (req.isAudio) {
                        {
                            bgAudioRequest = req
                            activePlayerRequest = null
                        }
                    } else {
                        null
                    },
                    onSwitchRequest = { next -> executeStartPlayback(next, expandOverlay = true) },
                    onMetadataEnriched = { enriched -> syncEnrichedAudioMetadata(enriched) },
                    repository = repository,
                )
            }

            pendingExternalRequest?.let { pendingReq ->
                key(pendingReq) {
                    ExternalPlayerPicker(
                        request = pendingReq,
                        onDismiss = { pendingExternalRequest = null },
                        onLaunched = {
                            pendingExternalRequest = null
                            bgAudioPlayer?.pause()
                            activePlayerRequest = null
                        },
                        onFallback = { message ->
                            pendingExternalRequest = null
                            executeStartPlayback(pendingReq, allowExternalPlayer = false)
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        },
                    )
                }
            }

            // 8. 蜂窝移动数据网络播放确认对话框
            pendingCellularRequest?.let { pendingReq ->
                val dismissPlayback: () -> Unit = {
                    pendingReq.blurayMainPlayback?.close()
                    pendingCellularRequest = null
                }
                AlertDialog(
                    onDismissRequest = dismissPlayback,
                    title = { Text(strings.text("当前使用移动数据网络")) },
                    text = { Text(strings.text("即将播放「%@」，在线音视频流可能消耗较多移动数据流量，是否继续？", "${pendingReq.title}")) },
                    dismissButton = {
                        TextButton(onClick = dismissPlayback) {
                            Text(moviePilotText("取消"))
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                pendingCellularRequest = null
                                cellularConfirmedInSession = true
                                executeStartPlayback(pendingReq, expandOverlay = true)
                            },
                        ) {
                            Text(moviePilotText("继续播放"), color = colors.accent)
                        }
                    },
                )
            }
        }
    }
}

/** 保活标签页和转场中的子页面各自绑定固定的卡片归属。 */
@Composable
private fun SaveableStateHolder.PageContent(key: String, content: @Composable () -> Unit) {
    SaveableStateProvider(key) {
        CompositionLocalProvider(LocalPetPageKey provides key, content = content)
    }
}

internal enum class MainTabClickAction {
    SwitchTab,
    ClearActiveStack,
    NoOp,
}

/** 根据当前激活的一级 Tab 与子栈状态判定点击底部/侧栏导航项应执行的动作。 */
internal fun resolveMainTabClick(
    currentTab: MainTab,
    clickedTab: MainTab,
    hasSubStack: Boolean,
): MainTabClickAction = when {
    clickedTab != currentTab -> MainTabClickAction.SwitchTab
    hasSubStack -> MainTabClickAction.ClearActiveStack
    else -> MainTabClickAction.NoOp
}
