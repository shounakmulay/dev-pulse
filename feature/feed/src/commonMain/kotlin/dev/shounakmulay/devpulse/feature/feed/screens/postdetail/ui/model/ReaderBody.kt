package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model

import androidx.compose.runtime.Immutable
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdownFlow
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContent
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.components.markdown.findChildOfTypeRecursive
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.components.markdown.hasReadableText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.intellij.markdown.MarkdownElementTypes

@Immutable
sealed interface ReaderBody {
    data object Loading : ReaderBody
    data class Readable(val markdown: State.Success, val hasReadableText: Boolean) : ReaderBody
    data object Missing : ReaderBody
    data object Failed : ReaderBody
}

internal suspend fun Result<RssFeedPostContent?>.toReaderBody(): ReaderBody = fold(
    onSuccess = { content ->
        val markdown = content?.content?.takeIf(String::isNotBlank) ?: return@fold ReaderBody.Missing
        when (val parsed = parseMarkdownFlow(markdown).first { it !is State.Loading }) {
            is State.Success -> {
                val hasText = parsed.node.hasReadableText(markdown)
                if (hasText || parsed.node.findChildOfTypeRecursive(MarkdownElementTypes.IMAGE) != null) {
                    ReaderBody.Readable(markdown = parsed, hasReadableText = hasText)
                } else {
                    ReaderBody.Missing
                }
            }

            is State.Error -> {
                val cause = parsed.result
                if (cause is CancellationException) throw cause
                ReaderBody.Failed
            }

            is State.Loading -> error("Expected a completed Markdown parse")
        }
    },
    onFailure = {
        if (it is CancellationException) throw it
        ReaderBody.Failed
    },
)

internal data class ReaderRecovery(val section: PostDetailScreenSection, val publisherUrl: String?)

internal fun PostDetailScreenSection.recovery(publisherUrl: String?) = ReaderRecovery(
    section = when (this) {
        PostDetailScreenSection.RSS -> PostDetailScreenSection.EXTRACTED
        PostDetailScreenSection.EXTRACTED -> PostDetailScreenSection.RSS
    },
    publisherUrl = publisherUrl?.takeIf(String::isNotBlank),
)
