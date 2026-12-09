package dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.components.feeds

import androidx.compose.foundation.lazy.LazyListScope
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackRetryRow
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsMenuItem
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsTarget
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.FeedHomeReadStatus
import dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.FeedHomeSection
import devpulse.core.resources.generated.resources.feed_action_retry
import devpulse.core.resources.generated.resources.feed_home_browse_feeds
import devpulse.core.resources.generated.resources.feed_list_empty
import devpulse.core.resources.generated.resources.feed_list_load_error
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.feedsSection(
    section: FeedHomeSection<UIFeed>,
    showHeaderImport: Boolean,
    onRetry: () -> Unit,
    onNavigateToAddFeed: () -> Unit,
    onNavigateToFeedList: () -> Unit,
    onFeedClick: (UIFeed) -> Unit,
    onFeedLongClick: (UIFeed) -> Unit,
    selectedOptions: FeedOptionsTarget?,
    onDismissOptions: (UUID) -> Unit,
    onOptionSelected: (UUID, FeedOptionsMenuItem) -> Unit,
) {
    val feeds = section.items
    val hasFeeds = !feeds.isNullOrEmpty()
    stickyHeader(key = "FeedsSectionHeader") {
        FeedsSectionHeader(
            showImport = showHeaderImport,
            showViewAll = hasFeeds,
            onNavigateToAddFeed = onNavigateToAddFeed,
            onNavigateToFeedList = onNavigateToFeedList,
        )
    }
    if (section.status == FeedHomeReadStatus.Failed) {
        item(key = "FeedsReadFailure") {
            val message = stringResource(stringRes.feed_list_load_error)
            val retry = DPFeedbackAction(label = stringResource(stringRes.feed_action_retry), onClick = onRetry)
            if (hasFeeds) {
                DPFeedbackRetryRow(message = message, action = retry)
            } else {
                DPContentFeedback(icon = DPIcons.Failed, title = message, primaryAction = retry)
            }
        }
    }
    if (section.showEmptyMessage) {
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
