package dev.shounakmulay.devpulse.feature.feed.components.discovery

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import dev.shounakmulay.devpulse.core.domain.models.feed.FeedDiscoveryQuery
import dev.shounakmulay.devpulse.feature.feed.model.UIDiscoveryFeed

internal const val DISCOVERY_SEARCH_MIN_LENGTH = 3

internal sealed interface DiscoveryPageItem {
    val query: FeedDiscoveryQuery

    data class Feed(val feed: UIDiscoveryFeed, override val query: FeedDiscoveryQuery) : DiscoveryPageItem
    data class Empty(override val query: FeedDiscoveryQuery) : DiscoveryPageItem
}

internal fun PagingData<UIDiscoveryFeed>.withDiscoveryQuery(query: FeedDiscoveryQuery): PagingData<DiscoveryPageItem> = map<UIDiscoveryFeed, DiscoveryPageItem> { DiscoveryPageItem.Feed(it, query) }
    .insertSeparators { before, after ->
        if (before == null && after == null) DiscoveryPageItem.Empty(query) else null
    }

internal enum class DiscoveryPagingEmpty {
    Collection,
    Search,
}

internal data class DiscoveryPagingFeedback(
    val displayedQuery: FeedDiscoveryQuery?,
    val empty: DiscoveryPagingEmpty?,
    val initialReadFailed: Boolean,
    val retryAtTop: Boolean,
    val retryAtEnd: Boolean,
)

internal fun discoveryPagingFeedback(first: DiscoveryPageItem?, loadStates: LoadStates?): DiscoveryPagingFeedback {
    val hasRows = first is DiscoveryPageItem.Feed
    val refreshFailed = loadStates?.refresh is LoadState.Error
    val empty = when ((first as? DiscoveryPageItem.Empty)?.query) {
        is FeedDiscoveryQuery.Collection -> DiscoveryPagingEmpty.Collection
        is FeedDiscoveryQuery.Search -> DiscoveryPagingEmpty.Search
        null -> null
    }
    return DiscoveryPagingFeedback(
        displayedQuery = first?.query,
        empty = empty.takeUnless { refreshFailed },
        initialReadFailed = refreshFailed && !hasRows,
        retryAtTop = hasRows && (refreshFailed || loadStates?.prepend is LoadState.Error),
        retryAtEnd = hasRows && loadStates?.append is LoadState.Error,
    )
}
