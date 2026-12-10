package dev.shounakmulay.devpulse.feature.feed.components.discovery

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.cachedIn
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.feed.FeedDiscoveryQuery
import dev.shounakmulay.devpulse.feature.feed.model.UIDiscoveryFeed
import dev.shounakmulay.devpulse.feature.feed.model.UIDiscoveryFeedImportState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoveryPagingFeedbackTest {
    @Test
    fun givenAnEmptyCollection_whenSearchCompletes_thenOnlyTheCompletedSearchOffersClearSearch() = runTest {
        val collectionId = UUID("collection")
        val query = MutableStateFlow<FeedDiscoveryQuery>(FeedDiscoveryQuery.Collection(collectionId))
        val searchResult = CompletableDeferred<List<UIDiscoveryFeed>>()
        val pendingSearch = FeedDiscoveryQuery.Search("missing", collectionId)
        val feeds = present(
            query.flatMapLatest { requested ->
                pages { results(if (requested == pendingSearch) searchResult.await() else emptyList()) }
            }
        )

        assertEquals(DiscoveryPagingEmpty.Collection, feeds.feedback().empty)
        query.value = pendingSearch
        runCurrent()
        assertNull(feeds.feedback(searching = true).empty)

        searchResult.complete(emptyList())
        runCurrent()
        assertEquals(DiscoveryPagingEmpty.Search, feeds.feedback(searching = true).empty)

        query.value = FeedDiscoveryQuery.Collection(collectionId)
        runCurrent()
        assertEquals(DiscoveryPagingEmpty.Collection, feeds.feedback().empty)
    }

    @Test
    fun givenAnInitialReadFailure_whenRetriedAndRefreshed_thenRetryKeepsRecoveredRowsVisible() = runTest {
        var shouldFail = true
        val feeds = present(
            pages {
                if (shouldFail) readFailure() else results(listOf(feed("Kotlin Weekly")))
            }
        )

        assertTrue(feeds.feedback().initialReadFailed)
        assertNull(feeds.feedback().empty)
        assertTrue(feeds.rows.isEmpty())

        shouldFail = false
        feeds.retry()
        runCurrent()
        assertFalse(feeds.feedback().initialReadFailed)
        assertEquals(listOf("Kotlin Weekly"), feeds.rows)

        shouldFail = true
        feeds.refresh()
        runCurrent()
        assertFalse(feeds.feedback().initialReadFailed)
        assertTrue(feeds.feedback().retryAtTop)
        assertFalse(feeds.feedback().retryAtEnd)
        assertEquals(listOf("Kotlin Weekly"), feeds.rows)
    }

    @Test
    fun givenVisibleCollectionFeeds_whenNextPageFails_thenRetryRecoversAtTheEndOfTheList() = runTest {
        var failAppend = true
        val feeds = present(
            pages { params ->
                when {
                    params is PagingSource.LoadParams.Refresh -> results(listOf(feed("Kotlin Weekly")), nextKey = 1)
                    failAppend -> readFailure()
                    else -> results(listOf(feed("Compose News")))
                }
            }
        )

        feeds[0]
        runCurrent()
        assertTrue(feeds.feedback().retryAtEnd)
        assertFalse(feeds.feedback().retryAtTop)
        assertEquals(listOf("Kotlin Weekly"), feeds.rows)

        failAppend = false
        feeds.retry()
        runCurrent()
        assertFalse(feeds.feedback().retryAtEnd)
        assertEquals(listOf("Kotlin Weekly", "Compose News"), feeds.rows)
    }

    private fun TestScope.present(pages: Flow<PagingData<UIDiscoveryFeed>>): PagingDataPresenter<UIDiscoveryFeed> {
        val presenter = object : PagingDataPresenter<UIDiscoveryFeed>(StandardTestDispatcher(testScheduler)) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<UIDiscoveryFeed>) = Unit
        }
        backgroundScope.launch { pages.cachedIn(backgroundScope).collectLatest(presenter::collectFrom) }
        runCurrent()
        return presenter
    }

    private fun PagingDataPresenter<UIDiscoveryFeed>.feedback(searching: Boolean = false): DiscoveryPagingFeedback =
        discoveryPagingFeedback(snapshot().items.isNotEmpty(), searching, loadStateFlow.value?.source)

    private val PagingDataPresenter<UIDiscoveryFeed>.rows: List<String>
        get() = snapshot().items.map { it.title }

    private fun pages(load: suspend (PagingSource.LoadParams<Int>) -> PagingSource.LoadResult<Int, UIDiscoveryFeed>) =
        Pager(PagingConfig(pageSize = 1, enablePlaceholders = false)) {
            object : PagingSource<Int, UIDiscoveryFeed>() {
                override suspend fun load(params: LoadParams<Int>): LoadResult<Int, UIDiscoveryFeed> = load.invoke(params)
                override fun getRefreshKey(state: PagingState<Int, UIDiscoveryFeed>): Int? = null
            }
        }.flow

    private fun results(
        feeds: List<UIDiscoveryFeed>,
        nextKey: Int? = null,
    ): PagingSource.LoadResult.Page<Int, UIDiscoveryFeed> =
        PagingSource.LoadResult.Page(data = feeds, prevKey = null, nextKey = nextKey)

    private fun readFailure(): PagingSource.LoadResult.Error<Int, UIDiscoveryFeed> =
        PagingSource.LoadResult.Error(IllegalStateException("Local read failed"))

    private fun feed(title: String): UIDiscoveryFeed = UIDiscoveryFeed(
        id = UUID(title),
        title = title,
        description = null,
        feedUrl = "https://example.com/rss",
        websiteUrl = null,
        imageUrl = null,
        initials = title.take(1),
        importState = UIDiscoveryFeedImportState.NotAdded,
    )
}
