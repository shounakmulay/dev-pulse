package dev.shounakmulay.devpulse.core.domain.feed.posts

import dev.shounakmulay.devpulse.core.common.coroutines.ApplicationScope
import dev.shounakmulay.devpulse.core.common.coroutines.DispatcherProvider
import dev.shounakmulay.devpulse.core.common.coroutines.runCatchingOnDefault
import dev.shounakmulay.devpulse.core.data.feed.repository.PostRepository
import dev.shounakmulay.devpulse.core.domain.feed.feed.ConvertToMarkdownUseCase
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContent
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContentType
import dev.shounakmulay.devpulse.core.domain.models.post.RssParsedPostContent
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import org.koin.core.annotation.Factory

@Factory
class GetPostContentUseCase(
    private val postRepository: PostRepository,
    private val savePostContentUseCase: SavePostContentUseCase,
    private val fetchPostContentUseCase: FetchPostContentUseCase,
    private val convertPostContentUseCase: ConvertToMarkdownUseCase,
    private val dispatcherProvider: DispatcherProvider,
    private val applicationScope: ApplicationScope,
) {
    suspend operator fun invoke(
        postId: UUID,
        type: RssFeedPostContentType,
    ) = dispatcherProvider.runCatchingOnDefault {
        require(
            type in setOf(
                RssFeedPostContentType.HTML,
                RssFeedPostContentType.MARKDOWN,
            ),
        ) {
            "Invalid post content type: $type"
        }

        val content = postRepository.getPostContent(
            postId = postId,
            type = type,
        )

        if (content != null && content.content.isNotBlank()) {
            return@runCatchingOnDefault content
        }

        val parsedContent = if (type == RssFeedPostContentType.MARKDOWN) tryParseFromHtml(postId) else null
        val resolvedContent = parsedContent ?: fetchPostContentUseCase(postId, type).getOrThrow()
        saveContentAsync(resolvedContent, postId)

        val readableContent = when (type) {
            RssFeedPostContentType.HTML -> resolvedContent.html
            RssFeedPostContentType.MARKDOWN -> resolvedContent.markdown
            else -> null
        }
        readableContent?.takeIf(String::isNotBlank)?.let { RssFeedPostContent(postId = postId, type = type, content = it) }
    }

    private suspend fun tryParseFromHtml(postId: UUID): RssParsedPostContent? {
        val htmlContent = postRepository.getPostContent(postId = postId, type = RssFeedPostContentType.HTML)
            ?.content?.takeIf(String::isNotBlank) ?: return null
        return convertPostContentUseCase(htmlContent).getOrThrow() ?: RssParsedPostContent(html = null, markdown = null)
    }

    private fun saveContentAsync(
        parsedContent: RssParsedPostContent,
        postId: UUID,
    ) = applicationScope.launch {
        buildList {
            parsedContent.html?.takeIf(String::isNotBlank)?.let {
                add(
                    async {
                        savePostContentUseCase(
                            postId = postId,
                            type = RssFeedPostContentType.HTML,
                            content = it,
                        )
                    },
                )
            }

            parsedContent.markdown?.takeIf(String::isNotBlank)?.let {
                add(
                    async {
                        savePostContentUseCase(
                            postId = postId,
                            type = RssFeedPostContentType.MARKDOWN,
                            content = it,
                        )
                    },
                )
            }
        }.awaitAll()
    }
}
