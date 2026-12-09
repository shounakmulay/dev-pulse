package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import dev.shounakmulay.devpulse.core.navigation.Navigator
import dev.shounakmulay.devpulse.core.navigation.Screen
import dev.shounakmulay.devpulse.core.ui.bottomsheet.rememberDPModalBottomSheetController
import dev.shounakmulay.devpulse.core.ui.content.ContentTextSettingsBottomSheet
import dev.shounakmulay.devpulse.core.ui.screen.Screen
import dev.shounakmulay.devpulse.feature.feed.components.browser.openBrowser
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.components.PostDetailContent
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.components.PostDetailFloatingToolbar
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.components.PostDetailTopAppBar
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.PostDetailScreenSection
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    viewModel: PostDetailViewModel,
    navigator: Navigator,
) {
    val uriHandler = LocalUriHandler.current
    val topAppBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Screen<PostDetailScreenState, PostDetailScreenEffect, PostDetailViewModel>(
        modifier = Modifier
            .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
        viewModel = viewModel,
        topAppBar = {
            PostDetailTopAppBar(navigator, topAppBarScrollBehavior)
        },
        onEffect = {
            when (it) {
                is PostDetailScreenEffect.OpenInBrowser -> openBrowser(
                    target = it.target,
                    uriHandler = uriHandler,
                    openInApp = { url -> navigator.navigate(Screen.WebView(url)) },
                )

                else -> viewModel.unhandledEffect(it)
            }
        },
    ) { state ->
        val scope = rememberCoroutineScope()
        val contentTextSettingsSheetController = rememberDPModalBottomSheetController(
            skipPartiallyExpanded = true,
        )
        val rssListState = rememberLazyListState()
        val extractedListState = rememberLazyListState()
        val listState = when (state.selectedSection) {
            PostDetailScreenSection.RSS -> rssListState
            PostDetailScreenSection.EXTRACTED -> extractedListState
        }

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                PostDetailContent(
                    state = state,
                    onReadChanged = { id, isRead ->
                        viewModel.onEvent(PostDetailScreenEvent.SetPostRead(id, isRead))
                    },
                    onContentAvailable = { viewModel.onEvent(PostDetailScreenEvent.ContentAvailable(it)) },
                    listState = listState,
                    onBookmarkChanged = {
                        viewModel.onEvent(PostDetailScreenEvent.SetPostBookmarked(it))
                    },
                    onOpenInBrowser = {
                        viewModel.onEvent(PostDetailScreenEvent.OpenInBrowser(it))
                    },
                    onOpenWebView = { navigator.navigate(Screen.WebView(it)) },
                    onSectionSelected = { viewModel.onEvent(PostDetailScreenEvent.OnSectionSelected(it)) },
                    onOpenContentTextSettings = { contentTextSettingsSheetController.show() },
                    onImageClick = { navigator.navigate(Screen.Tabs.Feed.ImageScreen(it)) },
                    onNavigateToFeed = { navigator.navigate(Screen.Tabs.Feed.FeedDetail(it)) },
                )
            }
            Box(Modifier.fillMaxWidth()) {
                PostDetailFloatingToolbar(
                    selectedSection = state.selectedSection,
                    onSectionSelected = {
                        if (state.selectedSection == it) {
                            scope.launch { listState.animateScrollToItem(0) }
                        } else {
                            viewModel.onEvent(PostDetailScreenEvent.OnSectionSelected(it))
                        }
                    },
                )
            }
        }

        ContentTextSettingsBottomSheet(
            controller = contentTextSettingsSheetController,
            onTextScaleChanged = {
                viewModel.onEvent(PostDetailScreenEvent.SetContentTextScale(it))
            },
            onLineHeightScaleChanged = {
                viewModel.onEvent(PostDetailScreenEvent.SetContentLineHeightScale(it))
            },
        )
    }
}
