package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.components.markdown

import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContent
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContentType
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.PostDetailScreenState
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.PostDetailScreenSection
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.ReaderBody
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.recovery
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.toReaderBody
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReaderBodyTest {
    @Test
    fun `Given RSS is ready and extraction is loading When switching tabs Then only the selected result is shown`() = runTest {
        val state = PostDetailScreenState(rssBody = body("Publisher summary"))

        assertEquals("Publisher summary", assertIs<ReaderBody.Readable>(state.selectedBody).markdown.content)
        val extracted = state.copy(selectedSection = PostDetailScreenSection.EXTRACTED)
        assertEquals(ReaderBody.Loading, extracted.selectedBody)
        val failed = extracted.copy(extractedBody = Result.failure<RssFeedPostContent?>(IllegalStateException()).toReaderBody())
        assertEquals(ReaderBody.Failed, failed.selectedBody)
        assertEquals("Publisher summary", assertIs<ReaderBody.Readable>(failed.copy(selectedSection = PostDetailScreenSection.RSS).selectedBody).markdown.content)
    }

    @Test
    fun `Given extracted content is ready and RSS is loading When switching back Then RSS keeps its own outcome`() = runTest {
        val extracted = PostDetailScreenState(selectedSection = PostDetailScreenSection.EXTRACTED, extractedBody = body("Extracted body"))

        assertEquals("Extracted body", assertIs<ReaderBody.Readable>(extracted.selectedBody).markdown.content)
        val rss = extracted.copy(selectedSection = PostDetailScreenSection.RSS)
        assertEquals(ReaderBody.Loading, rss.selectedBody)
        val failed = rss.copy(rssBody = Result.failure<RssFeedPostContent?>(IllegalStateException()).toReaderBody())
        assertEquals(ReaderBody.Failed, failed.selectedBody)
        assertEquals("Extracted body", assertIs<ReaderBody.Readable>(failed.copy(selectedSection = PostDetailScreenSection.EXTRACTED).selectedBody).markdown.content)
    }

    @Test
    fun `Given an unavailable body When choosing recovery Then the correct tab and publisher actions are available`() {
        val publisherUrl = "https://example.com/story"
        val rss = PostDetailScreenSection.RSS.recovery(publisherUrl)
        assertEquals(PostDetailScreenSection.EXTRACTED, rss.section)
        assertEquals(publisherUrl, rss.publisherUrl)
        val extracted = PostDetailScreenSection.EXTRACTED.recovery(" ")
        assertEquals(PostDetailScreenSection.RSS, extracted.section)
        assertNull(extracted.publisherUrl)
    }

    @Test
    fun `Given blank or nontext Markdown When parsing bodies Then only visible text qualifies for automatic read`() = runTest {
        assertEquals(ReaderBody.Missing, Result.success<RssFeedPostContent?>(null).toReaderBody())
        assertEquals(ReaderBody.Missing, body("  \n "))
        assertEquals(ReaderBody.Missing, body("---\n\n[reference]: https://example.com"))
        assertFalse(assertIs<ReaderBody.Readable>(body("![Alt text](https://example.com/image.png)")).hasReadableText)
        assertTrue(assertIs<ReaderBody.Readable>(body("# A publisher summary")).hasReadableText)
        assertTrue(assertIs<ReaderBody.Readable>(body("[A readable label](https://example.com/article)")).hasReadableText)
    }

    @Test
    fun `Given a cancelled body read When mapping its outcome Then cancellation propagates`() = runTest {
        assertFailsWith<CancellationException> { Result.failure<RssFeedPostContent?>(CancellationException()).toReaderBody() }
    }

    private suspend fun body(markdown: String): ReaderBody = Result.success(
        RssFeedPostContent(postId = UUID("post"), type = RssFeedPostContentType.RSS_MARKDOWN, content = markdown),
    ).toReaderBody()
}
