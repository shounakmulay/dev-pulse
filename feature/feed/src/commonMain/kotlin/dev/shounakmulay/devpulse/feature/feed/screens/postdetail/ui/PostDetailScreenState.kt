package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui

import androidx.compose.runtime.Immutable
import dev.shounakmulay.devpulse.core.ui.screen.ScreenState
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.PostDetailScreenSection
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.ReaderBody
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
@Immutable
data class PostDetailScreenState(
    val autoReadPending: Boolean = true,
    val isLoading: Boolean = false,
    val selectedSection: PostDetailScreenSection = PostDetailScreenSection.RSS,
    @Transient
    val post: UIFeedPost? = null,
    @Transient
    val extractedBody: ReaderBody = ReaderBody.Loading,
    @Transient
    val rssBody: ReaderBody = ReaderBody.Loading,
) : ScreenState {
    internal val selectedBody: ReaderBody
        get() = when (selectedSection) {
            PostDetailScreenSection.RSS -> rssBody
            PostDetailScreenSection.EXTRACTED -> extractedBody
        }
}
