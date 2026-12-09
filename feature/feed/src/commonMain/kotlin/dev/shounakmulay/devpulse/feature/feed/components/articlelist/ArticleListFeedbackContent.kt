package dev.shounakmulay.devpulse.feature.feed.components.articlelist

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackRetryRow
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.resources.stringRes
import devpulse.core.resources.generated.resources.article_list_empty
import devpulse.core.resources.generated.resources.article_list_filters_empty
import devpulse.core.resources.generated.resources.article_list_load_failed
import devpulse.core.resources.generated.resources.article_list_more_failed
import devpulse.core.resources.generated.resources.article_list_search_empty
import devpulse.core.resources.generated.resources.clear_filters
import devpulse.core.resources.generated.resources.feed_action_add_a_feed
import devpulse.core.resources.generated.resources.feed_search_clear
import devpulse.core.resources.generated.resources.retry
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ArticleListEmptyContent(
    state: ArticleListEmpty,
    onClearSearch: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
    onAddFeed: (() -> Unit)? = null,
    unconstrainedTitle: String = stringResource(stringRes.article_list_empty),
) {
    val clearSearch = DPFeedbackAction(stringResource(stringRes.feed_search_clear), onClearSearch)
    val clearFilters = DPFeedbackAction(stringResource(stringRes.clear_filters), onClearFilters)
    DPContentFeedback(
        modifier = modifier,
        icon = when (state) {
            ArticleListEmpty.AllArticles, ArticleListEmpty.Filters -> DPIcons.Article
            ArticleListEmpty.Search, ArticleListEmpty.SearchAndFilters -> DPIcons.Search
        },
        title = when (state) {
            ArticleListEmpty.AllArticles -> unconstrainedTitle
            ArticleListEmpty.Search, ArticleListEmpty.SearchAndFilters -> stringResource(stringRes.article_list_search_empty)
            ArticleListEmpty.Filters -> stringResource(stringRes.article_list_filters_empty)
        },
        primaryAction = when (state) {
            ArticleListEmpty.AllArticles -> onAddFeed?.let {
                DPFeedbackAction(stringResource(stringRes.feed_action_add_a_feed), it)
            }

            ArticleListEmpty.Search -> clearSearch

            ArticleListEmpty.Filters, ArticleListEmpty.SearchAndFilters -> clearFilters
        },
        secondaryAction = clearSearch.takeIf { state == ArticleListEmpty.SearchAndFilters },
    )
}

@Composable
internal fun ArticleListReadFailure(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DPContentFeedback(
        modifier = modifier,
        icon = DPIcons.Failed,
        title = stringResource(stringRes.article_list_load_failed),
        primaryAction = DPFeedbackAction(stringResource(stringRes.retry), onRetry),
    )
}

@Composable
internal fun ArticleListRetryRow(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    append: Boolean = false,
) {
    DPFeedbackRetryRow(
        modifier = modifier,
        message = stringResource(
            if (append) stringRes.article_list_more_failed else stringRes.article_list_load_failed,
        ),
        action = DPFeedbackAction(stringResource(stringRes.retry), onRetry),
    )
}
