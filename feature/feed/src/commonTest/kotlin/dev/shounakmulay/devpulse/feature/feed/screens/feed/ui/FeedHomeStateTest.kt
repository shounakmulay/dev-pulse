package dev.shounakmulay.devpulse.feature.feed.screens.feed.ui

import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeedHomeStateTest {

    @Test
    fun givenPendingReads_whenFeedsReturnEmpty_thenShowOnlyFirstRunFeedFeedback() {
        val pending = FeedScreenState()
        assertFalse(pending.feeds.showEmptyMessage)
        assertFalse(pending.showArticles)

        val firstRun = pending.copy(feeds = pending.feeds.withResult(Result.success(persistentListOf())))
        assertTrue(firstRun.feeds.showEmptyMessage)
        assertFalse(firstRun.showHeaderImport)
        assertFalse(firstRun.showArticles)
    }

    @Test
    fun givenNoFeeds_whenFirstSubscriptionArrives_thenArticlesCanShowItsOwnEmptyResult() {
        val firstRun = FeedScreenState(
            feeds = FeedHomeSection<UIFeed>().withResult(Result.success(persistentListOf())),
            articles = FeedHomeSection<UIFeedPost>().withResult(Result.success(persistentListOf())),
        )

        val subscribed = firstRun.copy(feeds = firstRun.feeds.withResult(Result.success(persistentListOf(feed))))
        assertFalse(subscribed.feeds.showEmptyMessage)
        assertTrue(subscribed.showHeaderImport)
        assertTrue(subscribed.showArticles)
        assertTrue(subscribed.articles.showEmptyMessage)
    }

    @Test
    fun givenAnInitialFeedReadError_whenRetrySucceedsEmpty_thenShowFirstRunFeedback() {
        val pending = FeedScreenState()
        val failed = pending.copy(feeds = pending.feeds.withResult(Result.failure(IllegalStateException())))
        assertEquals(FeedHomeReadStatus.Failed, failed.feeds.status)
        assertFalse(failed.feeds.showEmptyMessage)
        assertNull(failed.feeds.items)

        val retried = failed.copy(feeds = failed.feeds.copy(status = FeedHomeReadStatus.Pending))
        assertFalse(retried.feeds.showEmptyMessage)
        val recovered = retried.copy(feeds = retried.feeds.withResult(Result.success(persistentListOf())))
        assertTrue(recovered.feeds.showEmptyMessage)
        assertFalse(recovered.showArticles)
    }

    @Test
    fun givenVisibleArticles_whenTheirReadFailsAndRetries_thenKeepTheArticlesAndFeeds() {
        val loaded = FeedScreenState(
            feeds = FeedHomeSection<UIFeed>().withResult(Result.success(persistentListOf(feed))),
            articles = FeedHomeSection<UIFeedPost>().withResult(Result.success(persistentListOf(article))),
        )
        val failed = loaded.copy(articles = loaded.articles.withResult(Result.failure(IllegalStateException())))
        assertEquals(FeedHomeReadStatus.Failed, failed.articles.status)
        assertEquals(persistentListOf(article), failed.articles.items)
        assertEquals(loaded.feeds, failed.feeds)
        assertTrue(failed.showArticles)

        val retrying = failed.copy(articles = failed.articles.copy(status = FeedHomeReadStatus.Pending))
        assertEquals(persistentListOf(article), retrying.articles.items)
        val recovered = retrying.copy(articles = retrying.articles.withResult(Result.success(persistentListOf())))
        assertTrue(recovered.articles.showEmptyMessage)
        assertTrue(recovered.showArticles)
    }

    private val feed = UIFeed(
        id = UUID("00000000-0000-0000-0000-000000000001"),
        imageUrl = null,
        title = "Example",
        initials = "E",
        pinned = false,
        sourceUrl = "https://example.com/rss",
        websiteImageUrl = null,
    )

    private val article = UIFeedPost(
        id = UUID("00000000-0000-0000-0000-000000000002"),
        title = "Example article",
        sourceName = feed.title,
        sourceUrl = feed.sourceUrl,
        articleUrl = null,
        publishedText = null,
        imageUrl = null,
        summary = null,
        bookmarked = false,
        createdAt = "",
        feed = feed,
    )
}
