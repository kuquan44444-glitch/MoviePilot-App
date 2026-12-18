package com.moviepilot.feature.subscribe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.moviepilot.rustbridge.MediaCardItem
import com.moviepilot.rustbridge.MoviePilotRepository
import com.moviepilot.rustbridge.SubscribeItemDto

/**
 * 读取当前账号的稍后观看列表，供海报卡「已保存」徽标判定（对齐 iOS 按 `subscribed` 显示徽标，
 * 不再按媒体库入库状态显示绿色对勾）。
 *
 * @param refreshSignal 变化时重新读取（例如快捷保存成功后、页面回到前台时传入新值）
 */
@Composable
fun rememberWatchLaterSubscriptions(
    repository: MoviePilotRepository,
    refreshSignal: Any? = null,
): List<SubscribeItemDto> {
    var subscriptions by remember(repository) { mutableStateOf<List<SubscribeItemDto>>(emptyList()) }
    LaunchedEffect(repository, refreshSignal) {
        val loaded = runCatching { repository.fetchSubscriptions(forceRefresh = false) }.getOrNull()
        if (loaded != null) {
            subscriptions = loaded
        }
    }
    return subscriptions
}

/**
 * 判断媒体卡片是否已在稍后观看列表中：身份（来源 + 媒体 ID）优先，其次 TMDB ID，
 * 最后同名 + 年份兼容 + 同为剧集/电影，与仓库订阅状态匹配口径一致。
 */
fun MediaCardItem.isSavedToWatchLater(subscriptions: List<SubscribeItemDto>): Boolean {
    if (subscriptions.isEmpty()) return false
    val identity = MoviePilotRepository.normalizeCanonicalMediaIdentity(
        source = source,
        mediaId = mediaId,
        tmdbId = tmdbId,
        doubanId = doubanId,
        bangumiId = bangumiId,
        imdbId = imdbId,
        tvdbId = tvdbId,
    )
    val itemIsTv = MoviePilotRepository.isTvType(type)
    return subscriptions.any { sub ->
        val subIdentity = MoviePilotRepository.normalizeCanonicalMediaIdentity(sub.mediaSource, sub.mediaId)
        val sameIdentity = identity != null && subIdentity != null &&
            identity.first == subIdentity.first && identity.second == subIdentity.second
        val sameTmdb = tmdbId != null && (
            sub.mediaId == tmdbId.toString() ||
                sub.rawJson.contains("\"tmdbid\":$tmdbId")
            )
        val sameTitle = MoviePilotRepository.isTvType(sub.type) == itemIsTv &&
            sub.name == title &&
            (year.isBlank() || sub.year.isBlank() || sub.year == year)
        sameIdentity || sameTmdb || sameTitle
    }
}
