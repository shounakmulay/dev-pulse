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
    @Transient val feeds: FeedHomeSection<UIFeed> = FeedHomeSection(),
    @Transient val articles: FeedHomeSection<UIFeedPost> = FeedHomeSection(),
    @Transient
    val feedOptions: FeedOptionsState? = null,
) : ScreenState {
    internal val showHeaderImport: Boolean
        get() = feeds.items?.isNotEmpty() ?: (feeds.status == FeedHomeReadStatus.Failed)

    internal val showArticles: Boolean
        get() = feeds.items?.isNotEmpty()
            ?: (feeds.status == FeedHomeReadStatus.Failed || articles.items?.isNotEmpty() == true)
}

enum class FeedHomeReadStatus { Pending, Available, Failed }

@Immutable
data class FeedHomeSection<T>(
    val items: ImmutableList<T>? = null,
    val status: FeedHomeReadStatus = FeedHomeReadStatus.Pending,
) {
    internal val showEmptyMessage: Boolean
        get() = status == FeedHomeReadStatus.Available && items?.isEmpty() == true

    internal fun withResult(result: Result<ImmutableList<T>>): FeedHomeSection<T> = result.fold(
        onSuccess = { FeedHomeSection(items = it, status = FeedHomeReadStatus.Available) },
        onFailure = { copy(status = FeedHomeReadStatus.Failed) },
    )
}
