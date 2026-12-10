package dev.shounakmulay.devpulse.feature.feed.screens.feedlist.ui.components

import androidx.compose.runtime.Composable
import androidx.paging.LoadStates
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackRetryRow
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.feature.feed.components.paging.isPagingReadCompleteAndEmpty
import dev.shounakmulay.devpulse.feature.feed.components.paging.pagingReadFailure
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedListSource
import devpulse.core.resources.generated.resources.add_feed_action_import
import devpulse.core.resources.generated.resources.feed_list_empty
import devpulse.core.resources.generated.resources.feed_list_load_error
import devpulse.core.resources.generated.resources.feed_list_load_more_error
import devpulse.core.resources.generated.resources.feed_list_pinned_empty
import devpulse.core.resources.generated.resources.feed_list_search_empty
import devpulse.core.resources.generated.resources.feed_list_view_all
import devpulse.core.resources.generated.resources.feed_search_clear
import devpulse.core.resources.generated.resources.retry
import org.jetbrains.compose.resources.stringResource

internal enum class FeedListEmpty { All, Pinned, Search }

internal fun FeedListSource.emptyKind(): FeedListEmpty = when (this) {
    FeedListSource.All -> FeedListEmpty.All
    FeedListSource.Pinned -> FeedListEmpty.Pinned
    is FeedListSource.Search -> FeedListEmpty.Search
}

internal data class FeedListFeedback(
    val empty: FeedListEmpty?,
    val initialReadFailed: Boolean,
    val retryAtTop: Boolean,
    val retryAtEnd: Boolean,
)

internal fun feedListFeedback(hasRows: Boolean, emptyKind: FeedListEmpty?, loadStates: LoadStates?): FeedListFeedback {
    val failure = pagingReadFailure(hasRows = hasRows, loadStates = loadStates)
    val isEmpty = isPagingReadCompleteAndEmpty(hasRows = hasRows, loadStates = loadStates)
    return FeedListFeedback(
        empty = emptyKind.takeIf { isEmpty },
        initialReadFailed = failure.initialReadFailed,
        retryAtTop = failure.retryAtTop,
        retryAtEnd = failure.retryAtEnd,
    )
}

@Composable
internal fun FeedListEmptyContent(
    empty: FeedListEmpty,
    onImport: () -> Unit,
    onViewAll: () -> Unit,
    onClearSearch: () -> Unit,
) {
    val action = when (empty) {
        FeedListEmpty.All -> DPFeedbackAction(stringResource(stringRes.add_feed_action_import), onImport)
        FeedListEmpty.Pinned -> DPFeedbackAction(stringResource(stringRes.feed_list_view_all), onViewAll)
        FeedListEmpty.Search -> DPFeedbackAction(stringResource(stringRes.feed_search_clear), onClearSearch)
    }
    DPContentFeedback(
        icon = when (empty) {
            FeedListEmpty.All -> DPIcons.RssFeed
            FeedListEmpty.Pinned -> DPIcons.PinOutlined
            FeedListEmpty.Search -> DPIcons.Search
        },
        title = stringResource(
            when (empty) {
                FeedListEmpty.All -> stringRes.feed_list_empty
                FeedListEmpty.Pinned -> stringRes.feed_list_pinned_empty
                FeedListEmpty.Search -> stringRes.feed_list_search_empty
            },
        ),
        primaryAction = action,
    )
}

@Composable
internal fun FeedListReadFailure(onRetry: () -> Unit) {
    DPContentFeedback(
        icon = DPIcons.Failed,
        title = stringResource(stringRes.feed_list_load_error),
        primaryAction = DPFeedbackAction(stringResource(stringRes.retry), onRetry),
    )
}

@Composable
internal fun FeedListRetryRow(onRetry: () -> Unit, append: Boolean = false) {
    DPFeedbackRetryRow(
        message = stringResource(if (append) stringRes.feed_list_load_more_error else stringRes.feed_list_load_error),
        action = DPFeedbackAction(stringResource(stringRes.retry), onRetry),
    )
}
