package com.moviepilot.feature.dashboard

import com.moviepilot.designsystem.rememberMoviePilotStrings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moviepilot.designsystem.AdaptiveDeviceLayout
import com.moviepilot.designsystem.ExpressiveHeaderActionButton
import com.moviepilot.designsystem.ExpressiveTintedScaffold
import com.moviepilot.designsystem.LocalBottomOverlayInset
import com.moviepilot.designsystem.LocalMoviePilotColors
import com.moviepilot.designsystem.petCardEdge

/**
 * Android「更多」一级主 Tab（精简版）：仅保留音乐与设置入口，
 * 资源搜索、下载、文件、工作流、插件、站点与系统工具入口已移除。
 */
@Composable
fun WorkspaceHubScreen(
    onOpenSettings: () -> Unit = {},
    onOpenMusic: () -> Unit = {},
) {
    val strings = rememberMoviePilotStrings()
    val colors = LocalMoviePilotColors.current
    val margin = AdaptiveDeviceLayout.horizontalMargin()
    val bottomOverlayInset = LocalBottomOverlayInset.current
    val listState = rememberLazyListState()

    ExpressiveTintedScaffold(
        title = strings.text("更多"),
        actions = {
            ExpressiveHeaderActionButton(
                icon = Icons.Outlined.Settings,
                contentDescription = strings.text("设置"),
                onClick = onOpenSettings,
            )
        },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = margin,
                end = margin,
                top = 12.dp,
                bottom = bottomOverlayInset + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "hub_music") {
                CompactHorizontalBentoCard(
                    title = strings.text("音乐"),
                    icon = Icons.Rounded.MusicNote,
                    tint = colors.pink,
                    onClick = onOpenMusic,
                    modifier = Modifier.fillMaxWidth().height(68.dp),
                )
            }
            item(key = "hub_settings") {
                CompactHorizontalBentoCard(
                    title = strings.text("设置"),
                    icon = Icons.Outlined.Settings,
                    tint = colors.accent,
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().height(68.dp),
                )
            }
        }
    }
}

@Composable
private fun BentoFlatContainer(
    cornerRadius: Dp,
    borderColor: Color,
    tint: Color? = null,
    tintStrength: Float = 0f,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalMoviePilotColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (colors.isDark) {
        Color.White.copy(alpha = 0.09f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    }
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        shape = shape,
        color = baseFill,
        border = BorderStroke(0.75.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.petCardEdge(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (tint != null && tintStrength > 0f) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    tint.copy(alpha = tintStrength),
                                    tint.copy(alpha = tintStrength * 0.24f),
                                ),
                            ),
                        )
                    } else {
                        Modifier
                    },
                )
                .then(clickModifier),
        ) {
            content()
        }
    }
}

@Composable
private fun ResourcesHeroBentoCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = rememberMoviePilotStrings()
    val colors = LocalMoviePilotColors.current
    val heroAccent = colors.accent
    BentoFlatContainer(
        cornerRadius = 22.dp,
        borderColor = heroAccent.copy(alpha = if (colors.isDark) 0.30f else 0.22f),
        tint = heroAccent,
        tintStrength = if (colors.isDark) 0.24f else 0.12f,
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Rounded.TravelExplore,
            contentDescription = null,
            tint = heroAccent.copy(alpha = if (colors.isDark) 0.16f else 0.11f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-6).dp, y = (-4).dp)
                .size(58.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(heroAccent.copy(alpha = if (colors.isDark) 0.88f else 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.TravelExplore,
                    contentDescription = strings.text("站点资源"),
                    tint = if (colors.isDark) Color.White else heroAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.text("站点资源"),
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = strings.text("多站检索"),
                    color = heroAccent.copy(alpha = 0.92f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CompactHorizontalBentoCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMoviePilotColors.current
    BentoFlatContainer(
        cornerRadius = 20.dp,
        borderColor = if (colors.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f),
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
