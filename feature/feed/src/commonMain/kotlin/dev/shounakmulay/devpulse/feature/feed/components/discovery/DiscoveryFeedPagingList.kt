package dev.shounakmulay.devpulse.feature.feed.components.discovery

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackRetryRow
import dev.shounakmulay.devpulse.core.designsystem.components.DPTextView
import dev.shounakmulay.devpulse.core.designsystem.components.DPTextViewVariant
import dev.shounakmulay.devpulse.core.designsystem.compose.DPScreenPreview
import dev.shounakmulay.devpulse.core.designsystem.compose.Preview
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.feed.FeedDiscoveryQuery
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.feature.feed.preview.FeedPreviewData
import devpulse.core.resources.generated.resources.discovery_collection_empty
import devpulse.core.resources.generated.resources.discovery_load_failed
import devpulse.core.resources.generated.resources.discovery_more_feeds_load_failed
import devpulse.core.resources.generated.resources.discovery_no_results
import devpulse.core.resources.generated.resources.feed_search_clear
import devpulse.core.resources.generated.resources.retry
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DiscoveryFeedPagingList(
    feeds: LazyPagingItems<DiscoveryPageItem>,
    feedback: DiscoveryPagingFeedback,
    pendingImportIds: Set<UUID>,
    listState: LazyListState,
    onAddFeed: (UUID) -> Unit,
    onFeedClick: (UUID) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
    header: (LazyListScope.(FeedDiscoveryQuery?) -> Unit)? = null,
) {
    if (feedback.initialReadFailed) {
        DiscoveryReadFailure(
            modifier = modifier.fillMaxSize(),
            title = stringResource(stringRes.discovery_load_failed),
            onRetry = feeds::retry,
        )
        return
    }

    LazyColumn(modifier = modifier.fillMaxSize(), state = listState) {
        header?.invoke(this, feedback.displayedQuery)
        if (feedback.retryAtTop) {
            item {
                DiscoveryReadRetryRow(
                    message = stringResource(stringRes.discovery_load_failed),
                    onRetry = feeds::retry,
                )
            }
        }
        items(
            count = feeds.itemCount,
            key = feeds.itemKey { item -> (item as? DiscoveryPageItem.Feed)?.feed?.id?.value ?: "empty" },
        ) { index ->
            when (val pageItem = feeds[index]) {
                is DiscoveryPageItem.Feed -> {
                    val feed = pageItem.feed
                    DiscoveryFeedRow(
                        feed = feed,
                        pending = feed.id in pendingImportIds,
                        onAdd = { onAddFeed(feed.id) },
                        onClick = { onFeedClick(feed.id) },
                    )
                }

                is DiscoveryPageItem.Empty -> when (feedback.empty) {
                    DiscoveryPagingEmpty.Search -> DPContentFeedback(
                        modifier = Modifier.fillParentMaxSize(),
                        icon = DPIcons.Search,
                        title = stringResource(stringRes.discovery_no_results),
                        primaryAction = DPFeedbackAction(stringResource(stringRes.feed_search_clear), onClearSearch),
                    )

                    DiscoveryPagingEmpty.Collection -> DPContentFeedback(
                        icon = DPIcons.RssFeed,
                        title = stringResource(stringRes.discovery_collection_empty),
                    )

                    null -> Unit
                }

                null -> Unit
            }
        }
        if (feedback.retryAtEnd) {
            item {
                DiscoveryReadRetryRow(
                    message = stringResource(stringRes.discovery_more_feeds_load_failed),
                    onRetry = feeds::retry,
                )
            }
        }
    }
}

@Composable
internal fun DiscoveryReadFailure(
    title: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DPContentFeedback(
        modifier = modifier,
        icon = DPIcons.Failed,
        title = title,
        primaryAction = DPFeedbackAction(stringResource(stringRes.retry), onRetry),
    )
}

@Composable
internal fun DiscoveryReadRetryRow(message: String, onRetry: () -> Unit) {
    DPFeedbackRetryRow(
        message = message,
        action = DPFeedbackAction(stringResource(stringRes.retry), onRetry),
    )
}

@Composable
fun DiscoveryMessage(text: String) {
    DPTextView(
        text = text,
        variant = DPTextViewVariant.BodyLarge,
        modifier = Modifier.padding(LocalDPSpacing.current.lg),
    )
}

@DPScreenPreview
@Composable
private fun DiscoveryFeedPagingListContentPreview() {
    Preview {
        val feeds = remember {
            val query = FeedDiscoveryQuery.Search("Kotlin")
            MutableStateFlow(PagingData.from(listOf(FeedPreviewData.discoveryFeed)).withDiscoveryQuery(query))
        }.collectAsLazyPagingItems()
        DiscoveryFeedPagingList(
            feeds = feeds,
            feedback = discoveryPagingFeedback(feeds.itemSnapshotList.items.firstOrNull(), feeds.loadState.source),
            pendingImportIds = emptySet(),
            listState = rememberLazyListState(),
            onAddFeed = {},
            onFeedClick = {},
            onClearSearch = {},
        )
    }
}
