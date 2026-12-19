package com.moviepilot.feature.settings


import com.moviepilot.rustbridge.moviePilotCoreText
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.moviepilot.designsystem.NativeLanguageSettingsRow
import com.moviepilot.designsystem.rememberMoviePilotStrings
import com.moviepilot.designsystem.AdaptiveDeviceLayout
import com.moviepilot.designsystem.CinematicPanel
import com.moviepilot.designsystem.ExpressiveCornerStyle
import com.moviepilot.designsystem.ExpressiveHeaderActionButton
import com.moviepilot.designsystem.ExpressiveMorphingPlayButton
import com.moviepilot.designsystem.ExpressiveNavBarStyle
import com.moviepilot.designsystem.ExpressivePalettes
import com.moviepilot.designsystem.ExpressivePillTabRow
import com.moviepilot.designsystem.ExpressiveTintedScaffold
import com.moviepilot.designsystem.ExpressiveWavySlider
import com.moviepilot.designsystem.LocalAppearanceStore
import com.moviepilot.designsystem.LocalBottomOverlayInset
import com.moviepilot.designsystem.LocalMoviePilotColors
import com.moviepilot.designsystem.LocalSnackbarHostState
import com.moviepilot.designsystem.NativeAdaptiveBadge
import com.moviepilot.designsystem.NativeAdaptivePill
import com.moviepilot.designsystem.NativeAppearanceMode
import com.moviepilot.designsystem.NativeCardListSkeleton
import com.moviepilot.designsystem.NativeGlassSheet
import com.moviepilot.designsystem.NativeNetworkEntityLogo
import com.moviepilot.designsystem.NativeSegmentedControl
import com.moviepilot.designsystem.NativeSettingsDivider
import com.moviepilot.designsystem.NativeSettingsItemRow
import com.moviepilot.designsystem.NativeSettingsToggleRow
import com.moviepilot.designsystem.NativeSkeletonBlock
import com.moviepilot.designsystem.PlaybackPreferencesStore
import com.moviepilot.designsystem.PluginCardAccentColor
import com.moviepilot.designsystem.PluginCardAccentRgb
import com.moviepilot.designsystem.PluginIconAccentCache
import com.moviepilot.designsystem.ProvideSkeletonShimmer
import com.moviepilot.designsystem.SkeletonCardStyle
import com.moviepilot.designsystem.SkeletonSurfaceRole
import com.moviepilot.designsystem.AndroidKeepAlivePreferencesStore
import com.moviepilot.designsystem.SystemNotificationPreferencesStore
import com.moviepilot.designsystem.contrastingForeground
import com.moviepilot.designsystem.pluginCardBannerBackground
import com.moviepilot.designsystem.moviePilotText
import com.moviepilot.rustbridge.MoviePilotRepository
import com.moviepilot.rustbridge.PluginItemDto
import com.moviepilot.rustbridge.RustCoreBridge
import com.moviepilot.rustbridge.SessionState
import com.moviepilot.rustcore.PermissionsFfi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Android Material 3 设置主中心：
 * 真实存储空间卡、三枚快捷统计磁贴、完整基础与个性设置入口、下拉刷新与顶部状态栏渐进模糊。
 */
/** MoviePilot 设置中心；退出结果可反馈持久化失败，避免界面宣称已退出而令牌仍留在磁盘。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsHubScreen(
    repository: MoviePilotRepository,
    serverUrl: String,
    userName: String,
    onBack: (() -> Unit)? = null,
    onOpenMediaServers: () -> Unit,
    onOpenPlayback: () -> Unit,
    onOpenAppearance: () -> Unit,
    onLogout: () -> Boolean,
    onSwitchServer: (() -> Unit)? = null,
    onSendTestNotification: (() -> Boolean)? = null,
    onAutomaticAppUpdateChecksChanged: (Boolean) -> Unit = {},
    permissions: PermissionsFfi? = null,
    embedded: Boolean = false,
) {
    val strings = rememberMoviePilotStrings()
    val colors = LocalMoviePilotColors.current
    val appearance = LocalAppearanceStore.current
    val snackbar = LocalSnackbarHostState.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playbackPrefs = remember(context) { PlaybackPreferencesStore(context) }
    val systemNotifPrefs = remember(context) { SystemNotificationPreferencesStore(context) }
    val keepAlivePrefs = remember(context) { AndroidKeepAlivePreferencesStore(context) }
    var osNotifGranted by remember { mutableStateOf(hasAndroidSystemNotificationPermission(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                osNotifGranted = hasAndroidSystemNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        systemNotifPrefs.markPermissionPrompted()
        osNotifGranted = granted && hasAndroidSystemNotificationPermission(context)
        if (osNotifGranted) {
            systemNotifPrefs.updateEnabled(true)
            scope.launch { snackbar?.showSnackbar(strings.text("已开启安卓手机通知栏提醒")) }
        } else {
            scope.launch { snackbar?.showSnackbar(strings.text("系统通知权限未开启，可在系统设置中允许通知")) }
        }
    }
    val margin = AdaptiveDeviceLayout.horizontalMargin()
    val bottomOverlayInset = LocalBottomOverlayInset.current
    val host = serverUrl.substringAfter("://").substringBefore("/")
    val listState = rememberLazyListState()
    val isAdmin = permissions?.admin != false
    val initialSummary = remember { repository.cachedSettingsSummary }
    var mediaServersCount by remember { mutableIntStateOf(initialSummary?.mediaServersCount ?: 0) }
    var isLoading by remember { mutableStateOf(initialSummary == null) }
    var isRefreshing by remember { mutableStateOf(false) }

    suspend fun loadAll() {
        if (isAdmin) {
            mediaServersCount = repository.fetchMediaServers().count { it.enabled }
        }
        isLoading = false
        isRefreshing = false
    }

    LaunchedEffect(isAdmin) {
        if (repository.cachedSettingsSummary == null) {
            loadAll()
        }
    }

    val showInlineShimmer = isLoading && !isRefreshing

    val settingsSections: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // 1. 基础分组列表（非管理员展示本机播放偏好，管理员额外包含媒体服务器管理及个人账号绑定）
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.text("基础配置"), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
                        CinematicPanel(padding = 0.dp, showsShadow = false) {
                            Column {
                                if (isAdmin) {
                                    SettingsRow(Icons.Outlined.Dns, strings.text("媒体服务器"), strings.text("%d 个", mediaServersCount), onOpenMediaServers, isLoadingValue = showInlineShimmer)
                                    NativeSettingsDivider()
                                }
                                SettingsRow(Icons.Outlined.PlayCircle, strings.text("播放偏好"), playbackPrefs.summaryText(strings), onOpenPlayback)
                            }
                        }
                    }

                // 4. 通知与个性化
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.text("通知与个性化"), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
                        CinematicPanel(padding = 0.dp, showsShadow = false) {
                            Column {
                                val notifActive = systemNotifPrefs.systemBarNotificationsEnabled && osNotifGranted
                                NativeSettingsToggleRow(
                                    icon = Icons.Outlined.NotificationsActive,
                                    title = strings.text("手机通知栏提醒"),
                                    subtitle = when {
                                        notifActive -> strings.text("已开启安卓手机通知栏提醒")
                                        systemNotifPrefs.systemBarNotificationsEnabled -> strings.text("需授予系统通知权限以在手机通知栏接收消息")
                                        else -> strings.text("已关闭本机状态栏消息提醒")
                                    },
                                    subtitleMaxLines = 2,
                                    checked = notifActive,
                                    onCheckedChange = { wantEnable ->
                                        if (!wantEnable) {
                                            systemNotifPrefs.updateEnabled(false)
                                        } else {
                                            osNotifGranted = hasAndroidSystemNotificationPermission(context)
                                            if (osNotifGranted) {
                                                systemNotifPrefs.updateEnabled(true)
                                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !systemNotifPrefs.hasPromptedPermission) {
                                                systemNotifPrefs.updateEnabled(true)
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                systemNotifPrefs.updateEnabled(true)
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                openSystemAppNotificationSettings(context)
                                            }
                                        }
                                    },
                                    bottomContent = if (notifActive) {
                                        {
                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                NativeAdaptivePill(
                                                    title = strings.text("MP 系统通知"),
                                                    selected = systemNotifPrefs.includeSystemNotifications,
                                                    onClick = {
                                                        systemNotifPrefs.updateIncludeSystem(!systemNotifPrefs.includeSystemNotifications)
                                                    },
                                                )
                                                if (onSendTestNotification != null) {
                                                    NativeAdaptivePill(
                                                        title = strings.text("测试通知"),
                                                        selected = false,
                                                        onClick = {
                                                            val ok = onSendTestNotification()
                                                            scope.launch {
                                                                snackbar?.showSnackbar(
                                                                    if (ok) strings.text("测试通知已发送到手机通知栏") else strings.text("请先在系统设置中开启通知权限"),
                                                                )
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                )
                                NativeSettingsDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = strings.text("锁屏后台保活"),
                                            color = colors.textPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = if (keepAlivePrefs.backgroundKeepAliveEnabled) {
                                                strings.text("锁屏或退后台时以常驻通知持续同步消息，尽力维持后台 30 秒轮询，仍受系统限制")
                                            } else {
                                                strings.text("退后台后不再常驻通知，消息同步由 WorkManager 低频兜底")
                                            },
                                            color = colors.textMuted,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    Switch(
                                        checked = keepAlivePrefs.backgroundKeepAliveEnabled,
                                        onCheckedChange = { enabled ->
                                            keepAlivePrefs.updateEnabled(enabled)
                                            scope.launch {
                                                snackbar?.showSnackbar(
                                                    if (enabled) {
                                                        strings.text("已开启锁屏后台保活：尽力同步消息并显示常驻通知，仍受系统后台限制")
                                                    } else {
                                                        strings.text("已关闭锁屏后台保活")
                                                    },
                                                )
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = colors.accent,
                                            checkedThumbColor = colors.primaryButtonFg,
                                        ),
                                    )
                                }
                                NativeSettingsDivider()
                                NativeLanguageSettingsRow()
                                NativeSettingsDivider()
                                SettingsRow(Icons.Outlined.Palette, strings.text("外观与主题"), appearance.summaryText(strings), onOpenAppearance)
                                NativeSettingsDivider()
                            }
                        }
                    }

                // 5. 客户端版本与更新（独立卡片分组，彻底消除嵌套面板与错位标题）
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.text("客户端版本"), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
                        AppUpdateSettingsPanel(
                            updateRepository = remember(context) { AppUpdateRepository(context) },
                            onAutomaticChecksChanged = onAutomaticAppUpdateChecksChanged,
                        )
                    }

                // 6. 服务与账号
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.text("服务与账号"), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
                        CinematicPanel(padding = 0.dp, showsShadow = false) {
                            Column {
                                if (onSwitchServer != null) {
                                    NativeSettingsDivider()
                                    SettingsRow(
                                        icon = Icons.Outlined.Dns,
                                        title = strings.text("切换服务"),
                                        value = serverUrl.ifBlank { strings.text("选择或连接其他 MoviePilot 实例") },
                                        onClick = onSwitchServer,
                                    )
                                }
                                NativeSettingsDivider()
                                NativeSettingsItemRow(
                                    icon = Icons.AutoMirrored.Rounded.Logout,
                                    title = strings.text("退出登录（%@）", userName),
                                    iconTint = colors.danger,
                                    iconContainerColor = colors.danger.copy(alpha = 0.14f),
                                    titleColor = colors.danger,
                                    onClick = {
                                        if (!onLogout()) scope.launch {
                                            snackbar?.showSnackbar(strings.text("退出失败，本机登录状态未能安全保存；请重试"))
                                        }
                                    },
                                    trailing = {},
                                )
                            }
                        }
                    }
        }
    }
    if (embedded) {
        settingsSections()
    } else {
        ExpressiveTintedScaffold(
            title = strings.text("设置"),
            subtitle = host.ifBlank { strings.text("MoviePilot 实例配置") },
            onBack = onBack,
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { isRefreshing = true; scope.launch { loadAll() } },
                modifier = Modifier.fillMaxSize(),
            ) {
                ProvideSkeletonShimmer {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                            contentPadding = PaddingValues(start = margin, end = margin, top = 16.dp, bottom = bottomOverlayInset + 28.dp),
                        ) { item { settingsSections() } }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    dotColor: Color,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = LocalMoviePilotColors.current
    CinematicPanel(padding = 14.dp, modifier = modifier.clickable(onClick = onClick)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                if (isLoading) {
                    NativeSkeletonBlock(
                        cornerRadius = 4.dp,
                        role = SkeletonSurfaceRole.Bar,
                        modifier = Modifier.size(width = 48.dp, height = 11.dp),
                    )
                } else {
                    Text(subtitle, color = colors.textSecondary, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

/** 设置首页使用同一行样式显示图标、标题、可选状态和入口箭头。 */
@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    isLoadingValue: Boolean = false,
) {
    NativeSettingsItemRow(
        icon = icon,
        title = title,
        subtitle = value.takeIf { it.isNotBlank() },
        isLoadingSubtitle = isLoadingValue,
        onClick = onClick,
    )
}

/**
 * Android Material 3 Expressive 主题与外观中心：
 * 交互式实时预览舞台（染色顶栏 + 胶囊页签 + 流动波浪进度条 + 形变主播放钮）、
 * 深浅/跟随系统与 AMOLED 纯黑模式、5 套表现力主题色板、Android 12+ Material You 壁纸动态取色、
 * 播放封面动态取色、界面圆角尺度与底部导航栏风格自定义。
 */
@Composable
fun AppearanceSettingsScreen(onBack: () -> Unit) {
    val strings = rememberMoviePilotStrings()
    val colors = LocalMoviePilotColors.current
    val store = LocalAppearanceStore.current
    val margin = AdaptiveDeviceLayout.horizontalMargin()
    val paletteCols = if (LocalConfiguration.current.screenWidthDp >= 680) 3 else 2
    var previewPlaying by remember { mutableStateOf(true) }
    var previewProgress by remember { mutableStateOf(0.58f) }

    ExpressiveTintedScaffold(
        title = moviePilotText("主题与外观"),
        subtitle = store.summaryText(strings),
        onBack = onBack,
        actions = {
            ExpressiveHeaderActionButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = moviePilotText("恢复默认外观"),
                onClick = { store.resetToDefaults() },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = margin, end = margin, top = 16.dp, bottom = 56.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. 实时表现力预览舞台（可点击测试形变主钮与流动波浪进度条）
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(moviePilotText("实时预览"), color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(colors.sheetRadiusDp.dp))
                            .background(colors.headerTint)
                            .border(0.8.dp, colors.divider, RoundedCornerShape(colors.sheetRadiusDp.dp)),
                    ) {
                        Column {
                            // 模拟染色顶栏 + 表现力胶囊页签
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "MoviePilot",
                                        color = colors.headerTitle,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    NativeAdaptiveBadge(
                                        text = if (store.dynamicColorEnabled) "Material You" else store.currentPreset.titleZh,
                                        tint = colors.accent,
                                        filled = true,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text(moviePilotText("发现"), color = colors.primaryButtonFg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (colors.isDark) Color(0xFF0A1220).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.75f))
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text(moviePilotText("订阅"), color = colors.headerTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (colors.isDark) Color(0xFF0A1220).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.75f))
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text(moviePilotText("我的"), color = colors.headerTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (colors.isDark) Color(0xFF0A1220).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.75f))
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text(moviePilotText("更多"), color = colors.headerTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            // 模拟 28dp 圆角正文区 + 丝绒播控条预览
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(topStart = colors.sheetRadiusDp.dp, topEnd = colors.sheetRadiusDp.dp))
                                    .background(colors.sheetSurface)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(colors.cardRadiusDp.dp))
                                        .background(colors.playerTint)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = moviePilotText("正在播放 · 交互预览"),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        ExpressiveWavySlider(
                                            value = previewProgress,
                                            onValueChange = { previewProgress = it },
                                            onValueChangeFinished = {},
                                            isPlaying = previewPlaying,
                                            activeColor = colors.playerAccent,
                                            inactiveColor = Color.White.copy(alpha = 0.28f),
                                            modifier = Modifier.height(22.dp),
                                        )
                                    }
                                    ExpressiveMorphingPlayButton(
                                        isPlaying = previewPlaying,
                                        onClick = { previewPlaying = !previewPlaying },
                                        containerColor = colors.playerAccent,
                                        contentColor = colors.playerOnAccent,
                                        width = 50.dp,
                                        height = 46.dp,
                                        iconSize = 24.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. 外观模式 + AMOLED 纯黑开关
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(moviePilotText("显示模式"), color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                    val modes = listOf(
                        Triple(NativeAppearanceMode.Dark, moviePilotCoreText("深色"), Icons.Rounded.DarkMode),
                        Triple(NativeAppearanceMode.Light, moviePilotCoreText("浅色"), Icons.Rounded.LightMode),
                        Triple(NativeAppearanceMode.System, moviePilotCoreText("跟随系统"), Icons.Rounded.Contrast),
                    )
                    val selectedIdx = modes.indexOfFirst { it.first == store.mode }.coerceAtLeast(0)
                    NativeSegmentedControl(
                        options = modes.map { it.second },
                        selectedIndex = selectedIdx,
                        onSelect = { idx -> store.updateMode(modes[idx].first) },
                        icons = modes.map { it.third },
                    )
                    if (colors.isDark) {
                        CinematicPanel(padding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(moviePilotText("AMOLED 纯黑模式"), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(moviePilotText("深色画布切换纯黑 #000000，极致对比与省电"), color = colors.textMuted, fontSize = 12.sp)
                                }
                                Switch(
                                    checked = store.pureBlackDark,
                                    onCheckedChange = { store.updatePureBlackDark(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = colors.accent,
                                        checkedThumbColor = colors.primaryButtonFg,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // 3. 精选 Material 3 Expressive 主题色板（5 套高辨识度双色调色板，宽屏 3 列自适应）
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(moviePilotText("表现力主题色板"), color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                    ExpressivePalettes.all.chunked(paletteCols).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { preset ->
                                val selected = !store.dynamicColorEnabled && store.paletteId == preset.id
                                val tone = if (colors.isDark) preset.dark else preset.light
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(colors.cardRadiusDp.dp))
                                        .background(if (selected) colors.activeIndicator else colors.surfaceContainerLow)
                                        .border(
                                            width = if (selected) 1.8.dp else 0.7.dp,
                                            color = if (selected) colors.accent else colors.divider,
                                            shape = RoundedCornerShape(colors.cardRadiusDp.dp),
                                        )
                                        .clickable {
                                            store.updateDynamicColorEnabled(false)
                                            store.updatePalette(preset.id)
                                        }
                                        .padding(14.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        // 四分色环徽章：染色顶栏 + 主色 + 播控丝绒 + 画布
                                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawArc(tone.headerTint, 180f, 180f, true)
                                                drawArc(tone.primary, 0f, 110f, true)
                                                drawArc(tone.playerTint, 110f, 70f, true)
                                            }
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(tone.primary),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = tone.primary.contrastingForeground(),
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = preset.titleZh,
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = preset.subtitleZh,
                                                color = colors.textSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(paletteCols - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 4. 动态取色开关组（Material You 壁纸 + 播放封面自动着色）
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(moviePilotText("动态配色引擎"), color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                    CinematicPanel(padding = 0.dp) {
                        Column {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(moviePilotText("Material You 壁纸取色"), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                            NativeAdaptiveBadge("Android 12+", tint = colors.accent)
                                        }
                                        Text(moviePilotText("跟随系统壁纸自动生成表现力主题色"), color = colors.textMuted, fontSize = 12.sp)
                                    }
                                    Switch(
                                        checked = store.dynamicColorEnabled,
                                        onCheckedChange = { store.updateDynamicColorEnabled(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = colors.accent,
                                            checkedThumbColor = colors.primaryButtonFg,
                                        ),
                                    )
                                }
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(moviePilotText("播放封面动态取色"), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(moviePilotText("全屏播放与迷你条随封面自动着色"), color = colors.textMuted, fontSize = 12.sp)
                                }
                                Switch(
                                    checked = store.albumArtDynamicColor,
                                    onCheckedChange = { store.updateAlbumArtDynamicColor(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = colors.accent,
                                        checkedThumbColor = colors.primaryButtonFg,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // 5. 界面形状与导航栏样式自定义
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(moviePilotText("形状与导航布局"), color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                    CinematicPanel(padding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(moviePilotText("卡片圆角尺度"), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                val cornerOptions = ExpressiveCornerStyle.entries
                                NativeSegmentedControl(
                                    options = cornerOptions.map { it.title },
                                    selectedIndex = cornerOptions.indexOf(store.cornerStyle).coerceAtLeast(0),
                                    onSelect = { idx -> store.updateCornerStyle(cornerOptions[idx]) },
                                )
                            }
                            HorizontalDivider(color = colors.divider)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(moviePilotText("底部导航栏形态"), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                val navOptions = ExpressiveNavBarStyle.entries
                                NativeSegmentedControl(
                                    options = navOptions.map { it.title },
                                    selectedIndex = navOptions.indexOf(store.navBarStyle).coerceAtLeast(0),
                                    onSelect = { idx -> store.updateNavBarStyle(navOptions[idx]) },
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

/**
 * 判定插件是否声明使用模块联邦（`render_mode == "vue"`）组件自渲染：
