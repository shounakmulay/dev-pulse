package dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.components.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import dev.shounakmulay.devpulse.core.designsystem.components.DPButton
import dev.shounakmulay.devpulse.core.designsystem.components.DPButtonStyle
import dev.shounakmulay.devpulse.core.designsystem.components.DPButtonVariant
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackRetryRow
import dev.shounakmulay.devpulse.core.designsystem.components.DPSectionDivider
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.designsystem.theme.DPSize
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.FeedHomeReadStatus
import dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.FeedHomeSection
import devpulse.core.resources.generated.resources.article_list_empty
import devpulse.core.resources.generated.resources.article_list_load_failed
import devpulse.core.resources.generated.resources.feed_action_retry
import devpulse.core.resources.generated.resources.feed_articles
import devpulse.core.resources.generated.resources.view_all
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.postsSection(
    section: FeedHomeSection<UIFeedPost>,
    onRetry: () -> Unit,
    onReadChanged: (UUID, Boolean) -> Unit = { _, _ -> },
    onBookmarkChanged: (UIFeedPost, Boolean) -> Unit,
    onPostClick: (UIFeedPost) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onViewAll: () -> Unit,
) {
    stickyHeader(key = "ArticlesSectionHeader") {
        DPSectionDivider(
            title = stringResource(stringRes.feed_articles),
        ) {
            DPButton(
                text = stringResource(stringRes.view_all),
                onClick = onViewAll,
                variant = DPButtonVariant.Secondary,
                style = DPButtonStyle.Text,
                size = DPSize.Small,
            )
        }
    }
    val articles = section.items
    if (section.status == FeedHomeReadStatus.Failed) {
        item(key = "ArticlesReadFailure") {
            val message = stringResource(stringRes.article_list_load_failed)
            val retry = DPFeedbackAction(label = stringResource(stringRes.feed_action_retry), onClick = onRetry)
            if (articles.isNullOrEmpty()) {
                DPContentFeedback(icon = DPIcons.Failed, title = message, primaryAction = retry)
            } else {
                DPFeedbackRetryRow(message = message, action = retry)
            }
        }
    }
    if (section.showEmptyMessage) {
        item(key = "ArticlesEmpty") {
            DPContentFeedback(
                icon = DPIcons.Article,
                title = stringResource(stringRes.article_list_empty),
            )
        }
    }
    if (articles.isNullOrEmpty()) return
    item(key = "ArticlesContentSection") {
        val spacing = LocalDPSpacing.current

        val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
        val gridHeight by remember(windowSizeClass) {
            derivedStateOf {
                val isLarge =
                    windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND)
                if (isLarge) return@derivedStateOf 3 * 172

                return@derivedStateOf 2 * 172
            }
        }
        LazyHorizontalStaggeredGrid(
            rows = StaggeredGridCells.Adaptive(160.dp),
            modifier = Modifier.height(gridHeight.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.CenterVertically),
            horizontalItemSpacing = spacing.sm,
            contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
        ) {
            itemsIndexed(
                items = articles,
                key = { _, article -> article.id.value },
            ) { index, article ->
                val showImage by remember(article, index) {
                    derivedStateOf {
                        article.feed.pinned || (article.imageUrl != null && index % 2 == 0)
                    }
                }
                FeedPostGridCard(
                    showImage = showImage,
                    article = article,
                    onReadChanged = onReadChanged,
                    onBookmarkChanged = onBookmarkChanged,
                    onPostClick = onPostClick,
                    onOpenInBrowser = onOpenInBrowser,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}
