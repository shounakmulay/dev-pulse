package dev.shounakmulay.devpulse.feature.feed.components.articlelist

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.compose.LazyPagingItems
import dev.shounakmulay.devpulse.feature.feed.components.paging.pagingReadFailure
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost

internal enum class ArticleListEmpty {
    AllArticles,
    Search,
    Filters,
    SearchAndFilters,
}

internal data class ArticleListFeedback(
    val emptyState: ArticleListEmpty?,
    val initialReadFailed: Boolean,
    val retryAtTop: Boolean,
    val retryAtEnd: Boolean,
) {
    val controlsEnabled: Boolean get() = emptyState != ArticleListEmpty.AllArticles
}

internal fun LazyPagingItems<UIFeedPost>.articleListFeedback(
    hasSearch: Boolean,
    hasFilters: Boolean,
): ArticleListFeedback = articleListFeedback(
    hasRows = itemSnapshotList.items.isNotEmpty(),
    loadStates = loadState.source,
    hasSearch = hasSearch,
    hasFilters = hasFilters,
)

internal fun articleListFeedback(
    hasRows: Boolean,
    loadStates: LoadStates,
    hasSearch: Boolean,
    hasFilters: Boolean,
): ArticleListFeedback {
    val emptyState = if (!hasRows && loadStates.refresh is LoadState.NotLoading) {
        when {
            hasSearch && hasFilters -> ArticleListEmpty.SearchAndFilters
            hasSearch -> ArticleListEmpty.Search
            hasFilters -> ArticleListEmpty.Filters
            else -> ArticleListEmpty.AllArticles
        }
    } else {
        null
    }
    val failure = pagingReadFailure(hasRows = hasRows, loadStates = loadStates)
    return ArticleListFeedback(
        emptyState = emptyState,
        initialReadFailed = failure.initialReadFailed,
        retryAtTop = failure.retryAtTop,
        retryAtEnd = failure.retryAtEnd,
    )
}
