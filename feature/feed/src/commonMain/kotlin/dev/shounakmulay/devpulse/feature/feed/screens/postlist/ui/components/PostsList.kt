package dev.shounakmulay.devpulse.feature.feed.screens.postlist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.post.FeedsPostListItemVariant
import dev.shounakmulay.devpulse.core.ui.grid.adaptiveColumnsCount
import dev.shounakmulay.devpulse.core.ui.text.isNotNullOrEmpty
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticleListEmptyContent
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticleListFeedback
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticleListReadFailure
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticleListRetryRow
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticlePageItem
import dev.shounakmulay.devpulse.feature.feed.components.postFilterSort.PostSortAndFilterViewModel
import dev.shounakmulay.devpulse.feature.feed.components.postFilterSort.PostSortAndFilters
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import dev.shounakmulay.devpulse.feature.feed.screens.feed.ui.components.post.FeedPostListItem

@Composable
internal fun PostsList(
    modifier: Modifier = Modifier,
    lazyGridState: LazyGridState,
    postSortAndFilterViewModel: PostSortAndFilterViewModel,
    posts: LazyPagingItems<ArticlePageItem<UIFeedPost>>,
    feedback: ArticleListFeedback,
    postListItemVariant: FeedsPostListItemVariant,
    onReadChanged: (UUID, Boolean) -> Unit,
    onClearFilters: () -> Unit,
    onClearSearch: () -> Unit,
    onAddFeed: () -> Unit,
    onBookmarkChanged: (UIFeedPost, Boolean) -> Unit,
    onPostClick: (UIFeedPost) -> Unit,
    onOpenInBrowser: (String) -> Unit,
) {
    BoxWithConstraints {
        val columns = adaptiveColumnsCount()
        val spacing = LocalDPSpacing.current
        LazyVerticalGrid(
            modifier = modifier.fillMaxWidth(),
            state = lazyGridState,
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(bottom = spacing.listItemHeight),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            stickyHeader {
                Column {
                    PostSortAndFilters(
                        viewModel = postSortAndFilterViewModel,
                        controlsEnabled = feedback.controlsEnabled,
                    )
                    if (feedback.retryAtTop) {
                        ArticleListRetryRow(
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
                            onRetry = posts::retry,
                        )
                    }
                }
            }

            when {
                feedback.initialReadFailed -> item(
                    key = "article-list-read-failure",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    ArticleListReadFailure(onRetry = posts::retry)
                }

                feedback.emptyState != null -> item(
                    key = "article-list-empty",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    ArticleListEmptyContent(
                        state = feedback.emptyState,
                        onClearSearch = onClearSearch,
                        onClearFilters = onClearFilters,
                        onAddFeed = onAddFeed,
                    )
                }

                else -> items(
                    count = posts.itemCount,
                    key = posts.itemKey { item ->
                        when (item) {
                            is ArticlePageItem.Article -> item.value.id.value
                            is ArticlePageItem.Empty -> "article-list-empty-marker"
                        }
                    },
                ) { index ->
                    val post = (posts[index] as? ArticlePageItem.Article)?.value
                    if (post != null) {
                        FeedPostListItem(
                            modifier = Modifier.padding(horizontal = spacing.sm).animateItem(),
                            post = post,
                            onReadChanged = onReadChanged,
                            showImage = post.search == null,
                            variant = when {
                                post.search == null -> postListItemVariant
                                post.search.highlightedContent.isNotNullOrEmpty() -> FeedsPostListItemVariant.M
                                post.search.highlightedDescription.isNotNullOrEmpty() -> FeedsPostListItemVariant.S
                                else -> FeedsPostListItemVariant.XS
                            },
                            onBookmarkChanged = onBookmarkChanged,
                            onPostClick = onPostClick,
                            onOpenInBrowser = onOpenInBrowser,
                        )
                    }
                }
            }

            if (feedback.retryAtEnd) {
                item(
                    key = "article-list-append-failure",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    ArticleListRetryRow(onRetry = posts::retry, append = true)
                }
            }
        }
    }
}
