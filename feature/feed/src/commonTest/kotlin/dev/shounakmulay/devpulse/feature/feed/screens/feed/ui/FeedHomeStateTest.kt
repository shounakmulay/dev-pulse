package dev.shounakmulay.devpulse.feature.feed.screens.feed.ui

import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeedHomeStateTest {

    @Test
    fun givenNoFeedResultOrAnEmptyResult_thenHideHeaderImportAndArticles() {
        val pending = FeedScreenState()
        val firstRun = pending.copy(feeds = persistentListOf())

        assertFalse(pending.showHeaderImport)
        assertFalse(pending.showArticles)
        assertFalse(firstRun.showHeaderImport)
        assertFalse(firstRun.showArticles)
    }

    @Test
    fun givenFirstSubscription_thenShowHeaderImportAndArticles() {
        val subscribed = FeedScreenState(feeds = persistentListOf(feed), articles = persistentListOf())

        assertTrue(subscribed.showHeaderImport)
        assertTrue(subscribed.showArticles)
    }

    @Test
    fun givenAnInitialFeedReadError_thenKeepHeaderImportAndArticlesAvailable() {
        val failed = FeedScreenState(feedsReadFailed = true)

        assertTrue(failed.showHeaderImport)
        assertTrue(failed.showArticles)
    }

    @Test
    fun givenArticlesWhileFeedReadIsPending_thenShowArticles() {
        val pending = FeedScreenState(articles = persistentListOf(article))

        assertFalse(pending.showHeaderImport)
        assertTrue(pending.showArticles)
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
