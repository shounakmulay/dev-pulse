package dev.shounakmulay.devpulse.feature.feed.components.articlelist

import androidx.paging.PagingData
import dev.shounakmulay.devpulse.core.common.flow.debounceSearch
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostFilter
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostSort
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
internal data class ArticleListQuery(
    val sort: RssPostSort = RssPostSort.PublishedNewest,
    val filters: List<RssPostFilter> = emptyList(),
    val search: String? = null,
)

internal fun articleListQueries(
    sortAndFilters: Flow<Pair<RssPostSort?, List<RssPostFilter>>>,
    searchText: Flow<String>,
): Flow<ArticleListQuery> = combine(
    sortAndFilters,
    searchText.map { it.trim().takeIf { query -> query.length >= 3 } }
        .distinctUntilChanged()
        .debounceSearch(),
) { (sort, filters), search ->
    ArticleListQuery(
        sort = sort ?: RssPostSort.PublishedNewest,
        filters = filters.filterNot { it is RssPostFilter.SearchText || it.isEmpty() },
        search = search,
    )
}.distinctUntilChanged()

@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T : Any> Flow<ArticleListQuery>.articlePages(
    load: (ArticleListQuery) -> Flow<PagingData<T>>,
): Flow<PagingData<ArticlePageItem<T>>> = flatMapLatest { query ->
    load(query).map { it.withArticleListQuery(query) }
}
