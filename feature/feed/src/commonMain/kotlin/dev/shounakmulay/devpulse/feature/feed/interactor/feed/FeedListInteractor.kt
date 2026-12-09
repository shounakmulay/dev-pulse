package dev.shounakmulay.devpulse.feature.feed.interactor.feed

import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import dev.shounakmulay.devpulse.core.domain.feed.feed.GetPaginatedFeedSourcesUseCase
import dev.shounakmulay.devpulse.core.domain.feed.feed.GetPaginatedPinnedFeedSourcesUseCase
import dev.shounakmulay.devpulse.core.domain.feed.feed.SearchFeedsUseCase
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

internal sealed interface FeedListPageItem {
    data class Feed(val value: UIFeed) : FeedListPageItem
    data class Empty(val kind: FeedListEmpty) : FeedListPageItem
}

internal enum class FeedListEmpty { All, Pinned, Search }

internal fun PagingData<UIFeed>.withFeedListFeedback(empty: FeedListEmpty): PagingData<FeedListPageItem> = map<UIFeed, FeedListPageItem> { FeedListPageItem.Feed(it) }
    .insertSeparators { before, after ->
        if (before == null && after == null) FeedListPageItem.Empty(empty) else null
    }

@Factory
class FeedListInteractor(
    private val getPaginatedFeedSourcesUseCase: GetPaginatedFeedSourcesUseCase,
    private val getPaginatedPinnedFeedSourcesUseCase: GetPaginatedPinnedFeedSourcesUseCase,
    private val searchFeedsUseCase: SearchFeedsUseCase,
    private val feedInteractor: FeedInteractor,
    private val feedSearchInteractor: FeedSearchInteractor,
) {
    fun getUIFeedsFlow(
        sources: Flow<FeedListSource>,
        searchQueries: Flow<String>,
    ): Flow<PagingData<UIFeed>> = getUIFeedsFlow(sources, searchQueries) { pages, _, _ -> pages }

    internal fun getUIFeedsWithFeedbackFlow(
        sources: Flow<FeedListSource>,
        searchQueries: Flow<String>,
    ): Flow<PagingData<FeedListPageItem>> = getUIFeedsFlow(sources, searchQueries) { pages, source, query ->
        val empty = when {
            query.isNotBlank() -> FeedListEmpty.Search
            source == FeedListSource.Pinned -> FeedListEmpty.Pinned
            else -> FeedListEmpty.All
        }
        pages.withFeedListFeedback(empty)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T : Any> getUIFeedsFlow(
        sources: Flow<FeedListSource>,
        searchQueries: Flow<String>,
        transform: (PagingData<UIFeed>, FeedListSource, String) -> PagingData<T>,
    ): Flow<PagingData<T>> = combine(
        sources.distinctUntilChanged(),
        searchQueries.debouncedFeedSearchQueries(),
    ) { source, query -> source to query }
        .flatMapLatest { (source, query) ->
            val pages = when {
                query.isNotBlank() -> feedSearchInteractor.getUIFeedSearchFlow(searchFeedsUseCase(query))
                source == FeedListSource.Pinned -> feedInteractor.getUIFeedFlow(getPaginatedPinnedFeedSourcesUseCase())
                else -> feedInteractor.getUIFeedFlow(getPaginatedFeedSourcesUseCase())
            }
            pages.map { transform(it, source, query) }
        }
}

@OptIn(FlowPreview::class)
internal fun Flow<String>.debouncedFeedSearchQueries(): Flow<String> = map(String::trim)
    .distinctUntilChanged()
    .debounce { query -> if (query.length >= 3) 300L else 0L }
