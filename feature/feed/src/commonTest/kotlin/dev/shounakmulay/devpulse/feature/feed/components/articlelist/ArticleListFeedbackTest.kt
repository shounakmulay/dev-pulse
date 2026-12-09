package dev.shounakmulay.devpulse.feature.feed.components.articlelist

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.PagingSource
import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import androidx.paging.PagingState
import androidx.paging.cachedIn
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostFilter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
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
class ArticleListFeedbackTest {

    @Test
    fun givenNoArticles_whenFirstArticleArrives_thenSearchAndFiltersBecomeAvailable() = runTest {
        var rows = emptyList<String>()
        var source: PagingSource<Int, String>? = null
        val pager = Pager(pagingConfig) {
            source { page(rows) }.also { source = it }
        }
        val list = present(pager.flow.map { it.withArticleListQuery(ArticleListQuery()) })

        assertEquals(ArticleListEmpty.AllArticles, list.feedback.emptyState)
        assertFalse(list.feedback.controlsEnabled)

        rows = listOf("First article")
        checkNotNull(source).invalidate()
        runCurrent()

        assertNull(list.feedback.emptyState)
        assertTrue(list.feedback.controlsEnabled)
        assertEquals(listOf("First article"), list.rows)
    }

    @Test
    fun givenACompletedList_whenSearchIsPending_thenTheLastCompletedResultsStayVisible() = runTest {
        val search = MutableStateFlow("")
        val filters = MutableStateFlow(null to emptyList<RssPostFilter>())
        val firstSearch = CompletableDeferred<List<String>>()
        val supersededSearch = CompletableDeferred<List<String>>()
        val secondSearch = CompletableDeferred<List<String>>()
        val pages = articleListQueries(sortAndFilters = filters, searchText = search)
            .articlePages { query ->
                pages {
                    val data = when (query.search) {
                        "unmatched" -> firstSearch.await()
                        "superseded" -> supersededSearch.await()
                        "compose" -> secondSearch.await()
                        else -> listOf("First article")
                    }
                    page(data)
                }
            }
            .cachedIn(backgroundScope)
        val list = present(pages)

        search.value = "unmatched"
        advanceTimeBy(300)
        runCurrent()

        assertNull(list.feedback.displayedQuery?.search)
        assertNull(list.feedback.emptyState)
        assertEquals(listOf("First article"), list.rows)

        firstSearch.complete(emptyList())
        runCurrent()

        val unmatched = list.feedback
        assertEquals("unmatched", unmatched.displayedQuery?.search)
        assertEquals(ArticleListEmpty.Search, unmatched.emptyState)
        assertTrue(unmatched.controlsEnabled)

        search.value = "superseded"
        advanceTimeBy(300)
        runCurrent()
        search.value = "compose"
        advanceTimeBy(300)
        runCurrent()
        supersededSearch.complete(listOf("Late article"))
        runCurrent()

        assertEquals(unmatched, list.feedback)

        secondSearch.complete(listOf("Compose article"))
        runCurrent()

        assertEquals("compose", list.feedback.displayedQuery?.search)
        assertNull(list.feedback.emptyState)
        assertEquals(listOf("Compose article"), list.rows)
    }

    @Test
    fun givenAnInitialReadFailure_whenRetried_thenTheListDisplaysTheRecoveredArticles() = runTest {
        var recover = false
        val list = present(
            pages { if (recover) page(listOf("Recovered article")) else readFailure() }
                .map { it.withArticleListQuery(ArticleListQuery()) }
        )

        assertTrue(list.feedback.initialReadFailed)
        assertNull(list.feedback.emptyState)
        assertFalse(list.feedback.retryAtTop)
        assertFalse(list.feedback.retryAtEnd)

        recover = true
        list.retry()
        runCurrent()

        assertFalse(list.feedback.initialReadFailed)
        assertEquals(listOf("Recovered article"), list.rows)
    }

    @Test
    fun givenVisibleArticles_whenRefreshFails_thenRetryAppearsAboveTheRetainedRows() = runTest {
        var failRefresh = false
        val list = present(
            pages { if (failRefresh) readFailure() else page(listOf("Visible article")) }
                .map { it.withArticleListQuery(ArticleListQuery()) }
        )

        failRefresh = true
        list.refresh()
        runCurrent()

        assertTrue(list.feedback.retryAtTop)
        assertFalse(list.feedback.initialReadFailed)
        assertFalse(list.feedback.retryAtEnd)
        assertEquals(listOf("Visible article"), list.rows)

        failRefresh = false
        list.retry()
        runCurrent()

        assertFalse(list.feedback.retryAtTop)
        assertEquals(listOf("Visible article"), list.rows)
    }

    @Test
    fun givenVisibleArticles_whenAppendFails_thenRetryAppearsAfterTheRetainedRows() = runTest {
        var nextPageFails = true
        val list = present(
            pages { params ->
                when {
                    params is LoadParams.Refresh -> page(listOf("First article", "Second article"), nextKey = 2)
                    nextPageFails -> readFailure()
                    else -> page(listOf("Third article"))
                }
            }.map { it.withArticleListQuery(ArticleListQuery()) }
        )

        list[1]
        runCurrent()

        assertTrue(list.feedback.retryAtEnd)
        assertFalse(list.feedback.initialReadFailed)
        assertFalse(list.feedback.retryAtTop)
        assertEquals(listOf("First article", "Second article"), list.rows)

        nextPageFails = false
        list.retry()
        runCurrent()

        assertFalse(list.feedback.retryAtEnd)
        assertEquals(listOf("First article", "Second article", "Third article"), list.rows)
    }

    @Test
    fun givenAnEmptySearchWithFilters_whenEitherConstraintIsCleared_thenTheOtherRemainsApplied() = runTest {
        val search = MutableStateFlow("compose")
        val unread = RssPostFilter.ReadStatus(false)
        val filters = MutableStateFlow(null to listOf<RssPostFilter>(unread))
        val list = present(
            articleListQueries(sortAndFilters = filters, searchText = search)
                .articlePages { pages { page(emptyList()) } }
        )

        advanceTimeBy(300)
        runCurrent()
        assertEquals(ArticleListEmpty.SearchAndFilters, list.feedback.emptyState)
        assertTrue(list.feedback.controlsEnabled)

        search.value = ""
        runCurrent()

        assertEquals(ArticleListEmpty.Filters, list.feedback.emptyState)
        assertEquals(listOf(unread), list.feedback.displayedQuery?.filters)
        assertTrue(list.feedback.controlsEnabled)

        search.value = "compose"
        advanceTimeBy(300)
        runCurrent()

        filters.value = null to listOf(RssPostFilter.ReadStatus(null))
        runCurrent()

        assertEquals(ArticleListEmpty.Search, list.feedback.emptyState)
        assertEquals("compose", list.feedback.displayedQuery?.search)
        assertTrue(list.feedback.controlsEnabled)
    }

    private val pagingConfig = PagingConfig(pageSize = 2, enablePlaceholders = false)

    private fun pages(load: suspend (LoadParams<Int>) -> LoadResult<Int, String>): Flow<PagingData<String>> =
        Pager(pagingConfig) { source(load) }.flow

    private fun source(load: suspend (LoadParams<Int>) -> LoadResult<Int, String>): PagingSource<Int, String> =
        object : PagingSource<Int, String>() {
            override fun getRefreshKey(state: PagingState<Int, String>): Int? = null

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, String> = load.invoke(params)
        }

    private fun page(rows: List<String>, nextKey: Int? = null): LoadResult.Page<Int, String> =
        LoadResult.Page(data = rows, prevKey = null, nextKey = nextKey)

    private fun readFailure(): LoadResult.Error<Int, String> =
        LoadResult.Error(IllegalStateException("Read failed"))

    private fun TestScope.present(pages: Flow<PagingData<ArticlePageItem<String>>>): PagingDataPresenter<ArticlePageItem<String>> {
        val presenter = object : PagingDataPresenter<ArticlePageItem<String>>(StandardTestDispatcher(testScheduler)) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<ArticlePageItem<String>>) = Unit
        }
        backgroundScope.launch { pages.collectLatest(presenter::collectFrom) }
        runCurrent()
        return presenter
    }

    private val PagingDataPresenter<ArticlePageItem<String>>.feedback: ArticleListFeedback
        get() = articleListFeedback(snapshot().items, loadStateFlow.value?.source)

    private val PagingDataPresenter<ArticlePageItem<String>>.rows: List<String>
        get() = snapshot().items.filterIsInstance<ArticlePageItem.Article<String>>().map { it.value }
}
