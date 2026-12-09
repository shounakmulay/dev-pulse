package dev.shounakmulay.devpulse.feature.feed.screens.feeddetail.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.paging.compose.collectAsLazyPagingItems
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.navigation.Navigator
import dev.shounakmulay.devpulse.core.navigation.Screen
import dev.shounakmulay.devpulse.core.navigation.Screen.Tabs.Feed.FeedDetail
import dev.shounakmulay.devpulse.core.navigation.callbacks.OnTabReselect
import dev.shounakmulay.devpulse.core.navigation.removeFeedRoutes
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.core.ui.feedback.LocalSnackbarController
import dev.shounakmulay.devpulse.core.ui.list.ScrollToTopFAB
import dev.shounakmulay.devpulse.core.ui.list.paging.rememberPagingReturnPosition
import dev.shounakmulay.devpulse.core.ui.screen.Screen
import dev.shounakmulay.devpulse.core.ui.sharing.rememberSharingService
import dev.shounakmulay.devpulse.core.ui.text.resolve
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.articleListFeedback
import dev.shounakmulay.devpulse.feature.feed.components.browser.openBrowser
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedDeleteConfirmation
import dev.shounakmulay.devpulse.feature.feed.components.feedOptions.FeedOptionsState
import dev.shounakmulay.devpulse.feature.feed.components.postFilterSort.PostSortAndFilterEvent
import dev.shounakmulay.devpulse.feature.feed.components.postFilterSort.PostSortAndFilterViewModel
import dev.shounakmulay.devpulse.feature.feed.screens.feeddetail.ui.components.FeedDetailTopAppBar
import dev.shounakmulay.devpulse.feature.feed.screens.feeddetail.ui.components.FeedPostList
import devpulse.core.resources.generated.resources.feed_detail_go_back
import devpulse.core.resources.generated.resources.feed_detail_unavailable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeedDetailScreen(
    route: FeedDetail,
    navigator: Navigator,
    postSortAndFiltersViewModel: PostSortAndFilterViewModel,
    viewModel: FeedDetailViewModel,
) {
    val uriHandler = LocalUriHandler.current
    val snackbarController = LocalSnackbarController.current
    val posts = viewModel.posts.collectAsLazyPagingItems()
    val search by viewModel.articleSearch.collectAsState()
    val sortAndFilterState by postSortAndFiltersViewModel.state.collectAsState()
    val articleFeedback = posts.articleListFeedback(
        hasSearch = search != null,
        hasFilters = sortAndFilterState.filters.any { !it.isEmpty() },
    )
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val lazyGridState = rememberLazyGridState()
    val sharingService = rememberSharingService(onCopiedToClipboard = {})
    val positionRestoreController = rememberPagingReturnPosition(
        items = posts,
        gridState = lazyGridState,
        keyOf = { it.id.value },
        queryKey = Json.encodeToString(sortAndFilterState) + search.orEmpty(),
    )

    OnTabReselect(navigator = navigator, tab = Screen.Tabs.Feed) {
        if (viewModel.state.value.feed != null) {
            lazyGridState.animateScrollToItem(0)
        }
    }

    Screen(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        viewModel = viewModel,
        topAppBar = {
            FeedDetailTopAppBar(
                scrollBehavior = scrollBehavior,
                navigator = navigator,
                onPinToggled = {
                    viewModel.onEvent(FeedDetailScreenEvent.OnPinToggled)
                },
                onShowOptions = { viewModel.onEvent(FeedDetailScreenEvent.OnShowFeedOptions(it)) },
                onDismissOptions = { viewModel.onEvent(FeedDetailScreenEvent.HideFeedOptions(route.id)) },
                onMenuItemSelected = {
                    viewModel.onEvent(FeedDetailScreenEvent.OnFeedOptionSelected(it))
                },
                searchEnabled = articleFeedback.controlsEnabled,
                searchText = searchQuery,
                onSearchTextChange = {
                    viewModel.onEvent(FeedDetailScreenEvent.OnSearchTextChange(it))
                },
            )
        },
        floatingActionButton = {
            if (feed != null) {
                ScrollToTopFAB(lazyGridState, scrollBehavior)
            }
        },
        onEffect = {
            when (it) {
                is FeedDetailScreenEffect.OpenInBrowser -> openBrowser(
                    target = it.target,
                    uriHandler = uriHandler,
                    openInApp = { url -> navigator.navigate(Screen.WebView(url)) },
                )

                is FeedDetailScreenEffect.FeedDeleted -> navigator.removeFeedRoutes(it.feedId)

                is FeedDetailScreenEffect.ShowToast -> {
                    snackbarController.showSnackbar(it.message.resolve())
                }

                is FeedDetailScreenEffect.Share -> sharingService.share(text = it.text.resolve())

                else -> viewModel.unhandledEffect(it)
            }
        },
    ) { state ->
        FeedDeleteConfirmation(
            confirmation = state.feedOptions as? FeedOptionsState.ConfirmingDelete,
            onConfirm = { viewModel.onEvent(FeedDetailScreenEvent.ConfirmDelete) },
            onDismissRequest = { viewModel.onEvent(FeedDetailScreenEvent.DismissDelete) },
        )
        if (state.isLoading) return@Screen
        val feed = state.feed
        val uiFeed = state.uiFeed
        if (feed == null || uiFeed == null) {
            DPContentFeedback(
                modifier = Modifier.align(Alignment.Center),
                icon = DPIcons.RssFeed,
                title = stringResource(stringRes.feed_detail_unavailable),
                primaryAction = DPFeedbackAction(stringResource(stringRes.feed_detail_go_back)) {
                    navigator.removeFeedRoutes(route.id)
                },
            )
            return@Screen
        }

        FeedPostList(
            onOpenInBrowser = {
                viewModel.onEvent(FeedDetailScreenEvent.OpenInBrowser(it))
            },
            onReadChanged = { id, isRead ->
                viewModel.onEvent(FeedDetailScreenEvent.SetPostRead(id, isRead))
            },
            lazyGridState = lazyGridState,
            uiFeed = uiFeed,
            feed = feed,
            posts = posts,
            feedback = articleFeedback,
            postListItemVariant = state.feedPostListItemVariant,
            onBookmarkChanged = { selectedPost, bookmarked ->
                viewModel.onEvent(
                    FeedDetailScreenEvent.OnPostBookmarkChanged(
                        postId = selectedPost.id,
                        bookmarked = bookmarked,
                    ),
                )
            },
            onPostClick = {
                positionRestoreController.setItemToRestore(it.id.value)
                navigator.replaceOfSameType(Screen.Tabs.Feed.PostDetail(id = it.id, feedId = it.feed.id), onRootStack = true)
            },
            postSortAndFilterState = sortAndFilterState,
            onFilterUpdated = {
                postSortAndFiltersViewModel.onEvent(PostSortAndFilterEvent.OnFilterUpdated(it))
            },
            onSortUpdated = {
                postSortAndFiltersViewModel.onEvent(PostSortAndFilterEvent.OnSortUpdated(it))
            },
            clearFilters = {
                postSortAndFiltersViewModel.onEvent(PostSortAndFilterEvent.OnClearFilters)
            },
            clearSearch = {
                viewModel.onEvent(FeedDetailScreenEvent.OnSearchTextChange(""))
            },
        )
    }
}
