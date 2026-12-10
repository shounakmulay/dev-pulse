package dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.components.feeds

import androidx.compose.foundation.lazy.LazyListScope
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsMenuItem
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsTarget
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import devpulse.core.resources.generated.resources.feed_home_browse_feeds
import devpulse.core.resources.generated.resources.feed_list_empty
import devpulse.core.resources.generated.resources.feed_list_load_error
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.feedsSection(
    feeds: ImmutableList<UIFeed>?,
    readFailed: Boolean,
    showHeaderImport: Boolean,
    onNavigateToAddFeed: () -> Unit,
    onNavigateToFeedList: () -> Unit,
    onFeedClick: (UIFeed) -> Unit,
    onFeedLongClick: (UIFeed) -> Unit,
    selectedOptions: FeedOptionsTarget?,
    onDismissOptions: (UUID) -> Unit,
    onOptionSelected: (UUID, FeedOptionsMenuItem) -> Unit,
) {
    val hasFeeds = !feeds.isNullOrEmpty()
    stickyHeader(key = "FeedsSectionHeader") {
        FeedsSectionHeader(
            showImport = showHeaderImport,
            showViewAll = hasFeeds,
            onNavigateToAddFeed = onNavigateToAddFeed,
            onNavigateToFeedList = onNavigateToFeedList,
        )
    }
    if (readFailed) {
        item(key = "FeedsReadFailure") {
            DPContentFeedback(icon = DPIcons.Failed, title = stringResource(stringRes.feed_list_load_error))
        }
    } else if (feeds?.isEmpty() == true) {
        item(key = "FeedsFirstRun") {
            DPContentFeedback(
                icon = DPIcons.RssFeed,
                title = stringResource(stringRes.feed_list_empty),
                primaryAction = DPFeedbackAction(
                    label = stringResource(stringRes.feed_home_browse_feeds),
                    onClick = onNavigateToAddFeed,
                ),
            )
        }
    }
    if (!feeds.isNullOrEmpty()) {
        item(key = "FeedsSection") {
            PinnedAndRecentsGrid(
                pinnedAndRecentFeeds = feeds,
                onFeedClick = onFeedClick,
                onFeedLongClick = onFeedLongClick,
                selectedOptions = selectedOptions,
                onDismissOptions = onDismissOptions,
                onOptionSelected = onOptionSelected,
            )
        }
    }
}
