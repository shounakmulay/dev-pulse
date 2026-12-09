package dev.shounakmulay.devpulse.core.domain.feed.posts

import dev.shounakmulay.devpulse.core.common.coroutines.ApplicationScope
import dev.shounakmulay.devpulse.core.common.coroutines.DispatcherProvider
import dev.shounakmulay.devpulse.core.common.coroutines.runCatchingOnDefault
import dev.shounakmulay.devpulse.core.data.feed.repository.PostRepository
import dev.shounakmulay.devpulse.core.domain.feed.feed.ConvertToMarkdownUseCase
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContent
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContentType
import kotlinx.coroutines.launch
import org.koin.core.annotation.Factory

@Factory
class GetRssEncodedContentUseCase(
    private val postRepository: PostRepository,
    private val convertToMarkdownUseCase: ConvertToMarkdownUseCase,
    private val savePostContentUseCase: SavePostContentUseCase,
    private val applicationScope: ApplicationScope,
    private val dispatcherProvider: DispatcherProvider,
) {
    suspend operator fun invoke(
        postId: UUID,
        type: RssFeedPostContentType,
    ) = dispatcherProvider.runCatchingOnDefault {
        require(
            type in setOf(
                RssFeedPostContentType.RSS_HTML,
                RssFeedPostContentType.RSS_MARKDOWN,
            ),
        ) {
            "Invalid post content type: $type"
        }

        return@runCatchingOnDefault getEncodedContent(postId, type) ?: getEncodedDescription(postId)
    }

    private suspend fun getEncodedContent(
        postId: UUID,
        type: RssFeedPostContentType,
    ): RssFeedPostContent? {
        val content = postRepository.getPostRssEncodedContent(
            postId = postId,
            type = type,
        )

        if (content != null && content.content.isNotBlank()) return content
        if (type != RssFeedPostContentType.RSS_MARKDOWN) return null

        val html = postRepository.getPostRssEncodedContent(postId = postId, type = RssFeedPostContentType.RSS_HTML)
            ?.content
        return convertAndCacheMarkdown(postId, html)
    }

    private suspend fun getEncodedDescription(postId: UUID): RssFeedPostContent? = convertAndCacheMarkdown(postId, postRepository.getPostDescription(postId))

    private suspend fun convertAndCacheMarkdown(postId: UUID, html: String?): RssFeedPostContent? {
        if (html.isNullOrBlank()) return null
        val markdown = convertToMarkdownUseCase(html).getOrThrow()?.markdown
            ?.takeIf(String::isNotBlank) ?: return null
        applicationScope.launch {
            savePostContentUseCase(postId = postId, type = RssFeedPostContentType.RSS_MARKDOWN, content = markdown)
        }
        return RssFeedPostContent(postId = postId, type = RssFeedPostContentType.RSS_MARKDOWN, content = markdown)
    }
}
