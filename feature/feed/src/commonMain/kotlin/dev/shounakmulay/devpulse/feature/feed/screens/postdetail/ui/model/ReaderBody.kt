package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model

import androidx.compose.runtime.Immutable
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContent
import kotlinx.coroutines.CancellationException

@Immutable
sealed interface ReaderBody {
    data object Loading : ReaderBody
    data class Readable(val markdown: String) : ReaderBody
    data object Missing : ReaderBody
    data object Failed : ReaderBody
}

internal fun Result<RssFeedPostContent?>.toReaderBody(): ReaderBody = fold(
    onSuccess = { content ->
        val markdown = content?.content?.takeIf(String::isNotBlank) ?: return@fold ReaderBody.Missing
        ReaderBody.Readable(markdown)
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
