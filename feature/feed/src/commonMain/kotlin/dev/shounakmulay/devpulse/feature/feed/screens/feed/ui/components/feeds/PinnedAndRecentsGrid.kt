package dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.components.feeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import dev.shounakmulay.devpulse.core.designsystem.compose.DPScreenPreview
import dev.shounakmulay.devpulse.core.designsystem.compose.Preview
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsMenu
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsMenuItem
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsTarget
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import dev.shounakmulay.devpulse.feature.feed.preview.FeedPreviewData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
fun PinnedAndRecentsGrid(
    pinnedAndRecentFeeds: ImmutableList<UIFeed>,
    onFeedClick: (UIFeed) -> Unit,
    onFeedLongClick: (UIFeed) -> Unit,
    selectedOptions: FeedOptionsTarget?,
    onDismissOptions: (UUID) -> Unit,
    onOptionSelected: (UUID, FeedOptionsMenuItem) -> Unit,
) {
    val rowsCount = pinnedAndRecentsGridRowsCount(pinnedAndRecentFeeds.size)
    val spacing = LocalDPSpacing.current
    LazyHorizontalGrid(
        modifier = Modifier.heightIn(max = (rowsCount * 100).dp)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        rows = GridCells.Fixed(rowsCount),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        items(pinnedAndRecentFeeds, key = { it.id.value }) { item ->
            Box(Modifier.width(90.dp).animateItem()) {
                FeedsGridItem(
                    feedId = item.id,
                    imageUrl = item.websiteImageUrl,
                    title = item.title,
                    initials = item.initials,
                    pinned = item.pinned,
                    sourceUrl = item.sourceUrl,
                    onClick = { onFeedClick(item) },
                    onLongClick = { onFeedLongClick(item) },
                )
                if (selectedOptions?.feedId == item.id) {
                    DisposableEffect(item.id) {
                        onDispose { onDismissOptions(item.id) }
                    }
                    FeedOptionsMenu(
                        expanded = true,
                        onDismissRequest = { onDismissOptions(item.id) },
                        menuItems = selectedOptions.items,
                        onMenuItemSelected = { onOptionSelected(item.id, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun pinnedAndRecentsGridRowsCount(size: Int): Int {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val rowsCount by remember(windowSizeClass) {
        derivedStateOf {
            val isLarge =
                windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND)
            when {
                !isLarge && size > 4 -> 2
                else -> 1
            }
        }
    }
    return rowsCount
}

@DPScreenPreview
@Composable
private fun PinnedAndRecentsGridPreview() {
    Preview {
        PinnedAndRecentsGrid(
            pinnedAndRecentFeeds = persistentListOf(
                FeedPreviewData.feed,
                FeedPreviewData.feed.copy(
                    id = UUID("00000000-0000-0000-0000-000000000003"),
                    title = "Android Developers",
                    initials = "AD",
                    pinned = false,
                ),
            ),
            onFeedClick = {},
            onFeedLongClick = {},
            selectedOptions = null,
            onDismissOptions = {},
            onOptionSelected = { _, _ -> },
        )
    }
}
