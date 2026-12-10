package dev.shounakmulay.devpulse.feature.feed.components.discovery

import androidx.paging.LoadState
import androidx.paging.LoadStates
import dev.shounakmulay.devpulse.feature.feed.components.paging.pagingReadFailure

internal const val DISCOVERY_SEARCH_MIN_LENGTH = 3

internal enum class DiscoveryPagingEmpty {
    Collection,
    Search,
}

internal data class DiscoveryPagingFeedback(
    val empty: DiscoveryPagingEmpty?,
    val initialReadFailed: Boolean,
    val retryAtTop: Boolean,
    val retryAtEnd: Boolean,
)

internal fun discoveryPagingFeedback(hasRows: Boolean, searching: Boolean, loadStates: LoadStates?): DiscoveryPagingFeedback {
    val readFailure = pagingReadFailure(hasRows = hasRows, loadStates = loadStates)
    val empty = if (!hasRows && !readFailure.initialReadFailed && loadStates?.refresh is LoadState.NotLoading &&
        (loadStates.append as? LoadState.NotLoading)?.endOfPaginationReached == true
    ) {
        if (searching) DiscoveryPagingEmpty.Search else DiscoveryPagingEmpty.Collection
    } else {
        null
    }
    return DiscoveryPagingFeedback(
        empty = empty,
        initialReadFailed = readFailure.initialReadFailed,
        retryAtTop = readFailure.retryAtTop,
        retryAtEnd = readFailure.retryAtEnd,
    )
}
