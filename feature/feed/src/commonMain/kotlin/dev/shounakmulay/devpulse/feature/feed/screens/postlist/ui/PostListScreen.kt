package dev.shounakmulay.devpulse.feature.feed.screens.postlist.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.paging.compose.collectAsLazyPagingItems
import dev.shounakmulay.devpulse.core.designsystem.components.DPSearchTopAppBar
import dev.shounakmulay.devpulse.core.navigation.Navigator
import dev.shounakmulay.devpulse.core.navigation.Screen
import dev.shounakmulay.devpulse.core.navigation.callbacks.OnTabReselect
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.core.ui.appbar.expand
import dev.shounakmulay.devpulse.core.ui.button.DPBackNavigationIconButton
import dev.shounakmulay.devpulse.core.ui.list.ScrollToTopFAB
import dev.shounakmulay.devpulse.core.ui.list.isAtTop
import dev.shounakmulay.devpulse.core.ui.list.paging.rememberPagingReturnPosition
import dev.shounakmulay.devpulse.core.ui.screen.Screen
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticleListQuery
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticlePageItem
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.articleListFeedback
import dev.shounakmulay.devpulse.feature.feed.components.browser.openBrowser
import dev.shounakmulay.devpulse.feature.feed.components.postFilterSort.PostSortAndFilterEvent
import dev.shounakmulay.devpulse.feature.feed.components.postFilterSort.PostSortAndFilterViewModel
import dev.shounakmulay.devpulse.feature.feed.screens.postlist.ui.components.PostsList
import devpulse.core.resources.generated.resources.post_search
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PostListScreen(
    screen: Screen.Tabs.Feed.PostList,
    navigator: Navigator,
    postSortAndFilterViewModel: PostSortAndFilterViewModel = koinViewModel { parametersOf(screen) },
    viewModel: PostListViewModel = koinViewModel {
        parametersOf(postSortAndFilterViewModel.sortAndFiltersFlow)
    },
) {
    val uriHandler = LocalUriHandler.current
    val posts = viewModel.posts.collectAsLazyPagingItems()
    val feedback = articleListFeedback(posts.itemSnapshotList.items, posts.loadState.source)
    val displayedQuery = feedback.displayedQuery
    val queryKey = remember(displayedQuery) { displayedQuery?.let { Json.encodeToString(it) } }
    val lazyGridState = rememberLazyGridState()
    val appBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val returnPositionController = rememberPagingReturnPosition(
        items = posts,
        gridState = lazyGridState,
        keyOf = { (it as? ArticlePageItem.Article)?.value?.id?.value.orEmpty() },
        queryKey = queryKey,
    )

    OnTabReselect(navigator = navigator, tab = Screen.Tabs.Feed) {
        if (lazyGridState.isAtTop()) {
            if (feedback.controlsEnabled) searchFocusRequester.requestFocus()
        } else {
            lazyGridState.animateScrollToItem(0)
            appBarScrollBehavior.expand()
        }
    }

    var previousQuery by remember { mutableStateOf<ArticleListQuery?>(null) }
    LaunchedEffect(displayedQuery) {
        if (displayedQuery != null) {
            if (previousQuery != null && displayedQuery != previousQuery) {
                lazyGridState.requestScrollToItem(0)
            }
            previousQuery = displayedQuery
        }
    }

    LaunchedEffect(lazyGridState) {
        snapshotFlow { lazyGridState.isScrollInProgress }
            .collect { isScrolling ->
                if (isScrolling) {
                    keyboardController?.hide()
                }
            }
    }

    Screen(
        modifier = Modifier.nestedScroll(appBarScrollBehavior.nestedScrollConnection),
        viewModel = viewModel,
        topAppBar = {
            DPSearchTopAppBar(
                inputModifier = Modifier.focusRequester(searchFocusRequester),
                enabled = feedback.controlsEnabled,
                scrollBehavior = appBarScrollBehavior,
                placeholder = stringResource(stringRes.post_search),
                textValue = searchQuery,
                navigationIcon = {
                    DPBackNavigationIconButton(it) {
                        navigator.navigateBack()
                    }
                },
                onTextValueChange = {
                    viewModel.onEvent(PostListScreenEvent.OnSearchQueryChanged(it))
                },
            )
        },
        floatingActionButton = {
            ScrollToTopFAB(lazyGridState = lazyGridState, collapsedFraction = 0f) {
                appBarScrollBehavior.expand()
            }
        },
        onEffect = {
            when (it) {
                is PostListScreenEffect.OpenInBrowser -> openBrowser(
                    target = it.target,
                    uriHandler = uriHandler,
                    openInApp = { url -> navigator.navigate(Screen.WebView(url)) },
                )
            }
        },
    ) { state ->
        Column {
            PostsList(
                onOpenInBrowser = {
                    viewModel.onEvent(PostListScreenEvent.OpenInBrowser(it))
                },
                onReadChanged = { id, isRead ->
                    viewModel.onEvent(PostListScreenEvent.SetPostRead(id, isRead))
                },
                postSortAndFilterViewModel = postSortAndFilterViewModel,
                lazyGridState = lazyGridState,
                posts = posts,
                feedback = feedback,
                onClearFilters = {
                    postSortAndFilterViewModel.onEvent(PostSortAndFilterEvent.OnClearFilters)
                },
                onClearSearch = {
                    viewModel.onEvent(PostListScreenEvent.OnSearchQueryChanged(""))
                },
                onAddFeed = { navigator.navigate(Screen.Tabs.Feed.AddFeed) },
                postListItemVariant = state.feedPostListItemVariant,
                onBookmarkChanged = { post, bookmarked ->
                    viewModel.onEvent(
                        PostListScreenEvent.OnPostBookmarkChanged(
                            post.id,
                            bookmarked,
                        ),
                    )
                },
                onPostClick = {
                    returnPositionController.setItemToRestore(it.id.value)
                    navigator.replaceOfSameType(
                        Screen.Tabs.Feed.PostDetail(id = it.id, feedId = it.feed.id),
                        onRootStack = true,
                    )
                },
            )
        }
    }
}
