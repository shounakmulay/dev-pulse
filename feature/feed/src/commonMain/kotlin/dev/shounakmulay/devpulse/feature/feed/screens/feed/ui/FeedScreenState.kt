package dev.shounakmulay.devpulse.feature.feed.screens.feed.ui

import androidx.compose.runtime.Immutable
import dev.shounakmulay.devpulse.core.logging.consent.DPAnalyticsConsent
import dev.shounakmulay.devpulse.core.ui.screen.ScreenState
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsState
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import kotlinx.collections.immutable.ImmutableList
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
@Immutable
data class FeedScreenState(
    @Transient val telemetryConsent: DPAnalyticsConsent? = null,
    @Transient val isTelemetryConsentLoaded: Boolean = false,
    @Transient val isSavingTelemetryConsent: Boolean = false,
    @Transient val feeds: ImmutableList<UIFeed>? = null,
    @Transient val feedsReadFailed: Boolean = false,
    @Transient val articles: ImmutableList<UIFeedPost>? = null,
    @Transient val articlesReadFailed: Boolean = false,
    @Transient
    val feedOptions: FeedOptionsState? = null,
) : ScreenState {
    internal val showHeaderImport: Boolean
        get() = feeds?.isNotEmpty() ?: feedsReadFailed

    internal val showArticles: Boolean
        get() = feeds?.isNotEmpty()
            ?: (feedsReadFailed || articles?.isNotEmpty() == true)
}
