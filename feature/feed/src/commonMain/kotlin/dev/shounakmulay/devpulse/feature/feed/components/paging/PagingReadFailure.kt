package dev.shounakmulay.devpulse.feature.feed.components.paging

import androidx.paging.LoadState
import androidx.paging.LoadStates

internal data class PagingReadFailure(
    val initialReadFailed: Boolean,
    val retryAtTop: Boolean,
    val retryAtEnd: Boolean,
)

internal fun pagingReadFailure(hasRows: Boolean, loadStates: LoadStates?): PagingReadFailure {
    val refreshFailed = loadStates?.refresh is LoadState.Error
    return PagingReadFailure(
        initialReadFailed = refreshFailed && !hasRows,
        retryAtTop = hasRows && (refreshFailed || loadStates?.prepend is LoadState.Error),
        retryAtEnd = hasRows && loadStates?.append is LoadState.Error,
    )
}

internal fun isPagingReadCompleteAndEmpty(hasRows: Boolean, loadStates: LoadStates?): Boolean = !hasRows && loadStates?.refresh is LoadState.NotLoading &&
    (loadStates.append as? LoadState.NotLoading)?.endOfPaginationReached == true
