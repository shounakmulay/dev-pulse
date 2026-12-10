package dev.shounakmulay.devpulse.feature.feed.screens.feedlist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.paging.PagingData
import dev.shounakmulay.devpulse.core.designsystem.compose.DPScreenPreview
import dev.shounakmulay.devpulse.core.designsystem.compose.Preview
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.ui.grid.adaptiveColumnsCount
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsMenu
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsMenuItem
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsTarget
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedListPages
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedListSource
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import dev.shounakmulay.devpulse.feature.feed.preview.FeedPreviewData
import dev.shounakmulay.devpulse.feature.feed.screens.feedlist.ui.FeedListPresenter
import dev.shounakmulay.devpulse.feature.feed.screens.feedlist.ui.model.UISelectedTab

@Composable
internal fun FeedsList(
    feeds: FeedListPresenter,
    lazyGridState: LazyGridState,
    selectedTab: UISelectedTab,
    onTabSelected: (UISelectedTab) -> Unit,
    onTogglePinned: (UIFeed, Boolean) -> Unit,
    selectedOptions: FeedOptionsTarget?,
    onShowOptions: (UIFeed) -> Unit,
    onDismissOptions: (UUID) -> Unit,
    onOptionSelected: (UUID, FeedOptionsMenuItem) -> Unit,
    onFeedItemClick: (UIFeed) -> Unit,
    onClearSearch: () -> Unit,
    onNavigationToImportFeeds: () -> Unit,
) {
    val snapshot = feeds.items
    val loadStates by feeds.loadStateFlow.collectAsState()
    val feedback = feedListFeedback(
        hasRows = snapshot.items.isNotEmpty(),
        emptyKind = feeds.presentedSource?.emptyKind(),
        loadStates = loadStates?.source,
    )
    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        state = lazyGridState,
        columns = GridCells.Fixed(adaptiveColumnsCount()),
        contentPadding = PaddingValues(bottom = LocalDPSpacing.current.listItemHeight),
        horizontalArrangement = Arrangement.spacedBy(LocalDPSpacing.current.md),
        verticalArrangement = Arrangement.spacedBy(LocalDPSpacing.current.md),
    ) {
        stickyHeader(key = "feed-filters") {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                FilterTabs(selectedTab = selectedTab, onClick = onTabSelected)
            }
        }

        when {
            feedback.initialReadFailed -> item(key = "initial-error", span = { GridItemSpan(maxLineSpan) }) {
                FeedListReadFailure(onRetry = feeds::retry)
            }

            feedback.retryAtTop -> item(key = "refresh-error", span = { GridItemSpan(maxLineSpan) }) {
                FeedListRetryRow(onRetry = feeds::retry)
            }

            feedback.empty != null -> item(key = "empty-feeds", span = { GridItemSpan(maxLineSpan) }) {
                FeedListEmptyContent(
                    empty = feedback.empty,
                    onImport = onNavigationToImportFeeds,
                    onViewAll = { onTabSelected(UISelectedTab.ALL) },
                    onClearSearch = onClearSearch,
                )
            }
        }

        if (snapshot.items.isNotEmpty()) {
            items(
                count = snapshot.items.size,
                key = { index ->
                    snapshot.items[index].id.value
                },
            ) { index ->
                val feed = feeds[snapshot.placeholdersBefore + index] ?: return@items
                var pressOffset by remember { mutableStateOf(DpOffset.Zero) }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                pressOffset =
                                    DpOffset(down.position.x.toDp(), down.position.y.toDp())
                            }
                        },
                ) {
                    FeedListRow(
                        feed = feed,
                        onTogglePinned = { onTogglePinned(feed, it) },
                        onLongClick = { onShowOptions(feed) },
                        onClick = { onFeedItemClick(feed) },
                    )
                    if (selectedOptions?.feedId == feed.id) {
                        DisposableEffect(feed.id) {
                            onDispose { onDismissOptions(feed.id) }
                        }
                        Box(Modifier.offset(pressOffset.x, pressOffset.y)) {
                            FeedOptionsMenu(
                                expanded = true,
                                menuItems = selectedOptions.items,
                                onMenuItemSelected = { onOptionSelected(feed.id, it) },
                                onDismissRequest = { onDismissOptions(feed.id) },
                            )
                        }
                    }
                }
            }
        }

        if (feedback.retryAtEnd) {
            item(key = "append-error", span = { GridItemSpan(maxLineSpan) }) {
                FeedListRetryRow(onRetry = feeds::retry, append = true)
            }
        }
    }
}

@DPScreenPreview
@Composable
private fun FeedsListPreview() {
    Preview {
        val feeds = remember { FeedListPresenter() }
        LaunchedEffect(feeds) {
            feeds.collectPages(FeedListPages(FeedListSource.All, PagingData.from(listOf(FeedPreviewData.feed))))
        }
        FeedsList(
            feeds = feeds,
            lazyGridState = rememberLazyGridState(),
            selectedTab = UISelectedTab.entries.first(),
            onTabSelected = {},
            onTogglePinned = { _, _ -> },
            selectedOptions = null,
            onShowOptions = {},
            onDismissOptions = {},
            onOptionSelected = { _, _ -> },
            onFeedItemClick = {},
            onNavigationToImportFeeds = {},
            onClearSearch = {},
        )
    }
}
