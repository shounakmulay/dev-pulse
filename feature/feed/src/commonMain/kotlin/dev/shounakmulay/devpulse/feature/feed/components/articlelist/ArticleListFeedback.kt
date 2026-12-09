package dev.shounakmulay.devpulse.feature.feed.components.articlelist

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map

internal sealed interface ArticlePageItem<out T : Any> {
    val query: ArticleListQuery

    data class Article<T : Any>(val value: T, override val query: ArticleListQuery) : ArticlePageItem<T>
    data class Empty(override val query: ArticleListQuery) : ArticlePageItem<Nothing>
}

internal fun <T : Any> PagingData<T>.withArticleListQuery(query: ArticleListQuery): PagingData<ArticlePageItem<T>> = map<T, ArticlePageItem<T>> { ArticlePageItem.Article(it, query) }
    .insertSeparators { before, after ->
        if (before == null && after == null) ArticlePageItem.Empty(query) else null
    }

internal enum class ArticleListEmpty {
    AllArticles,
    Search,
    Filters,
    SearchAndFilters,
}

internal data class ArticleListFeedback(
    val displayedQuery: ArticleListQuery?,
    val emptyState: ArticleListEmpty?,
    val controlsEnabled: Boolean,
    val initialReadFailed: Boolean,
    val retryAtTop: Boolean,
    val retryAtEnd: Boolean,
)

internal fun articleListFeedback(
    items: List<ArticlePageItem<*>>,
    loadStates: LoadStates?,
): ArticleListFeedback {
    val first = items.firstOrNull()
    val emptyState = (first as? ArticlePageItem.Empty)?.query?.let { query ->
        when {
            query.search != null && query.filters.isNotEmpty() -> ArticleListEmpty.SearchAndFilters
            query.search != null -> ArticleListEmpty.Search
            query.filters.isNotEmpty() -> ArticleListEmpty.Filters
            else -> ArticleListEmpty.AllArticles
        }
    }
    val hasRows = first is ArticlePageItem.Article
    val refreshFailed = loadStates?.refresh is LoadState.Error
    return ArticleListFeedback(
        displayedQuery = first?.query,
        emptyState = emptyState.takeUnless { refreshFailed },
        controlsEnabled = emptyState != ArticleListEmpty.AllArticles,
        initialReadFailed = refreshFailed && !hasRows,
        retryAtTop = hasRows && (refreshFailed || loadStates?.prepend is LoadState.Error),
        retryAtEnd = hasRows && loadStates?.append is LoadState.Error,
    )
}
