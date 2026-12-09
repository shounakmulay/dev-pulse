package dev.shounakmulay.devpulse.feature.feed.components.articlelist

import androidx.paging.LoadState
import androidx.paging.LoadStates
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArticleListFeedbackTest {
    private val idle = LoadState.NotLoading(endOfPaginationReached = false)
    private val failure = LoadState.Error(IllegalStateException("Read failed"))
    private val complete = LoadStates(refresh = idle, prepend = idle, append = idle)

    @Test
    fun givenNoConstraints_whenAnEmptyReadCompletes_thenOnlyTheEmptyListDisablesControls() {
        val pending = articleListFeedback(
            hasRows = false,
            loadStates = complete.copy(refresh = LoadState.Loading),
            hasSearch = false,
            hasFilters = false,
        )
        assertNull(pending.emptyState)
        assertTrue(pending.controlsEnabled)
        val empty = articleListFeedback(hasRows = false, loadStates = complete, hasSearch = false, hasFilters = false)
        assertEquals(ArticleListEmpty.AllArticles, empty.emptyState)
        assertFalse(empty.controlsEnabled)
        val populated = articleListFeedback(hasRows = true, loadStates = complete, hasSearch = false, hasFilters = false)
        assertNull(populated.emptyState)
        assertTrue(populated.controlsEnabled)
    }

    @Test
    fun givenAnEmptyResult_whenConstraintsChange_thenFeedbackMatchesTheActiveConstraints() {
        val both = articleListFeedback(hasRows = false, loadStates = complete, hasSearch = true, hasFilters = true)
        assertEquals(ArticleListEmpty.SearchAndFilters, both.emptyState)
        assertTrue(both.controlsEnabled)
        val filters = articleListFeedback(hasRows = false, loadStates = complete, hasSearch = false, hasFilters = true)
        assertEquals(ArticleListEmpty.Filters, filters.emptyState)
        val search = articleListFeedback(hasRows = false, loadStates = complete, hasSearch = true, hasFilters = false)
        assertEquals(ArticleListEmpty.Search, search.emptyState)
    }

    @Test
    fun givenAFailedRead_whenRowsAreAvailable_thenRetryAppearsBesideTheList() {
        val refreshFailed = complete.copy(refresh = failure)
        val firstRead = articleListFeedback(hasRows = false, loadStates = refreshFailed, hasSearch = false, hasFilters = false)
        assertNull(firstRead.emptyState)
        assertTrue(firstRead.initialReadFailed)
        val refresh = articleListFeedback(hasRows = true, loadStates = refreshFailed, hasSearch = false, hasFilters = false)
        assertFalse(refresh.initialReadFailed)
        assertTrue(refresh.retryAtTop)
        val append = articleListFeedback(
            hasRows = true,
            loadStates = complete.copy(append = failure),
            hasSearch = false,
            hasFilters = false,
        )
        assertFalse(append.initialReadFailed)
        assertTrue(append.retryAtEnd)
    }
}
