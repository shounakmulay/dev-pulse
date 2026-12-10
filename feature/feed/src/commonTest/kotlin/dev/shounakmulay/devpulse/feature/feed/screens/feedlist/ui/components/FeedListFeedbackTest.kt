package dev.shounakmulay.devpulse.feature.feed.screens.feedlist.ui.components

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import androidx.paging.PagingState
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedListPages
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedListSource
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.debouncedFeedSearchQueries
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import dev.shounakmulay.devpulse.feature.feed.preview.FeedPreviewData
import dev.shounakmulay.devpulse.feature.feed.screens.feedlist.ui.FeedListPresenter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FeedListFeedbackTest {

    @Test
    fun givenAnEmptyPinnedTab_whenSearchIsPending_thenFeedbackFollowsPresentedPages() = runTest {
        val search = MutableStateFlow("")
        val queuedSearch = CompletableDeferred<Unit>()
        val staleSearch = CompletableDeferred<Unit>()
        val list = present(
            search.debouncedFeedSearchQueries().flatMapLatest { query ->
                val source = if (query.isBlank()) FeedListSource.Pinned else FeedListSource.Search(query)
                pages {
                    when (query) {
                        "stale" -> staleSearch.await()
                        "missing" -> queuedSearch.await()
                    }
                    page()
                }.map { FeedListPages(source, it) }
            }
        )

        assertEquals(FeedListEmpty.Pinned, list.feedback().empty)

        search.value = "stale"
        runCurrent()
        assertEquals(FeedListEmpty.Pinned, list.feedback().empty)
        advanceTimeBy(299)
        runCurrent()
        assertEquals(FeedListEmpty.Pinned, list.feedback().empty)
        advanceTimeBy(1)
        runCurrent()
        search.value = "missing"
        advanceTimeBy(300)
        runCurrent()
        staleSearch.complete(Unit)
        runCurrent()

        assertNull(list.feedback().empty)

        queuedSearch.complete(Unit)
        runCurrent()
        assertEquals(FeedListEmpty.Search, list.feedback().empty)

        search.value = ""
        assertEquals(FeedListEmpty.Search, list.feedback().empty)
        runCurrent()
        assertEquals(FeedListEmpty.Pinned, list.feedback().empty)
    }

    @Test
    fun givenAFailedFirstRead_whenRetryFindsAnEmptyAllTab_thenImportIsAvailable() = runTest {
        var recover = false
        val list = present(allFeeds { if (recover) page() else failure() })

        assertTrue(list.feedback().initialReadFailed)
        assertNull(list.feedback().empty)

        recover = true
        list.retry()
        runCurrent()

        assertFalse(list.feedback().initialReadFailed)
        assertEquals(FeedListEmpty.All, list.feedback().empty)
    }

    @Test
    fun givenVisibleFeeds_whenNextPageOrRefreshFails_thenRowsStayAvailableWithLocalRetry() = runTest {
        val feed = FeedPreviewData.feed
        var failRefresh = false
        val list = present(
            allFeeds { params ->
                when {
                    params is LoadParams.Refresh && !failRefresh -> page(listOf(feed), nextKey = 1)
                    else -> failure()
                }
            }
        )

        list[0]
        runCurrent()

        assertTrue(list.feedback().retryAtEnd)
        assertFalse(list.feedback().retryAtTop)
        assertEquals(listOf(feed), list.snapshot().items)

        failRefresh = true
        list.refresh()
        runCurrent()

        assertFalse(list.feedback().initialReadFailed)
        assertTrue(list.feedback().retryAtTop)
        assertEquals(listOf(feed), list.snapshot().items)
    }

    private fun pages(
        load: suspend (LoadParams<Int>) -> LoadResult<Int, UIFeed>,
    ): Flow<PagingData<UIFeed>> = Pager(PagingConfig(pageSize = 1)) {
        object : PagingSource<Int, UIFeed>() {
            override fun getRefreshKey(state: PagingState<Int, UIFeed>): Int? = null

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, UIFeed> = load.invoke(params)
        }
    }.flow

    private fun page(rows: List<UIFeed> = emptyList(), nextKey: Int? = null): LoadResult.Page<Int, UIFeed> =
        LoadResult.Page(data = rows, prevKey = null, nextKey = nextKey)

    private fun failure(): LoadResult.Error<Int, UIFeed> = LoadResult.Error(IllegalStateException("Read failed"))

    private fun allFeeds(load: suspend (LoadParams<Int>) -> LoadResult<Int, UIFeed>): Flow<FeedListPages> =
        pages(load).map { FeedListPages(FeedListSource.All, it) }

    private fun TestScope.present(pages: Flow<FeedListPages>): FeedListPresenter {
        val presenter = FeedListPresenter(StandardTestDispatcher(testScheduler))
        backgroundScope.launch { pages.collectLatest(presenter::collectPages) }
        runCurrent()
        return presenter
    }

    private fun FeedListPresenter.feedback(): FeedListFeedback = feedListFeedback(
        hasRows = items.items.isNotEmpty(),
        emptyKind = presentedSource?.emptyKind(),
        loadStates = loadStateFlow.value?.source,
    )
}
