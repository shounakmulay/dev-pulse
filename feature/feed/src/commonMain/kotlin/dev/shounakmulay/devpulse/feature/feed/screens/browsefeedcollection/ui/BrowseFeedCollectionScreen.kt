package dev.shounakmulay.devpulse.feature.feed.screens.browsefeedcollection.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.paging.compose.collectAsLazyPagingItems
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPSearchTopAppBar
import dev.shounakmulay.devpulse.core.designsystem.components.DPSectionDivider
import dev.shounakmulay.devpulse.core.designsystem.components.DPTextView
import dev.shounakmulay.devpulse.core.designsystem.components.DPTextViewVariant
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.navigation.Navigator
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.core.ui.button.DPBackNavigationIconButton
import dev.shounakmulay.devpulse.core.ui.feedback.LocalSnackbarController
import dev.shounakmulay.devpulse.core.ui.text.resolve
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DISCOVERY_SEARCH_MIN_LENGTH
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryFeedDetailsBottomSheet
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryFeedPagingList
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryMessage
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryReadFailure
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryReadRetryRow
import dev.shounakmulay.devpulse.feature.feed.components.discovery.discoveryPagingFeedback
import devpulse.core.resources.generated.resources.discovery_collection_load_failed
import devpulse.core.resources.generated.resources.discovery_collection_removed
import devpulse.core.resources.generated.resources.discovery_search_collection
import devpulse.core.resources.generated.resources.post_search_minimum_length
import org.jetbrains.compose.resources.stringResource
import dev.shounakmulay.devpulse.core.ui.screen.Screen as MviScreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BrowseFeedCollectionScreen(
    viewModel: BrowseFeedCollectionViewModel,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val feeds = viewModel.feeds.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    val snackbarController = LocalSnackbarController.current
    val appBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    MviScreen(
        viewModel = viewModel,
        modifier = modifier.nestedScroll(appBarScrollBehavior.nestedScrollConnection),
        topAppBar = {
            DPSearchTopAppBar(
                scrollBehavior = appBarScrollBehavior,
                placeholder = stringResource(stringRes.discovery_search_collection),
                textValue = searchQuery,
                onTextValueChange = {
                    viewModel.onEvent(
                        BrowseFeedCollectionScreenEvent.OnSearchQueryChanged(
                            it,
                        ),
                    )
                },
                navigationIcon = { modifier ->
                    DPBackNavigationIconButton(modifier) { navigator.navigateBack() }
                },
            )
        },
        onEffect = {
            when (it) {
                is BrowseFeedCollectionScreenEffect.ShowToast -> snackbarController.showSnackbar(it.message.resolve())
                else -> viewModel.unhandledEffect(it)
            }
        },
    ) { state ->
        Column(Modifier.fillMaxSize()) {
            when (val content = state.content) {
                BrowseFeedCollectionContent.Loading -> Unit

                BrowseFeedCollectionContent.Missing -> DPContentFeedback(
                    modifier = Modifier.fillMaxSize(),
                    icon = DPIcons.RssFeed,
                    title = stringResource(stringRes.discovery_collection_removed),
                )

                BrowseFeedCollectionContent.Failed -> DiscoveryReadFailure(
                    modifier = Modifier.fillMaxSize(),
                    title = stringResource(stringRes.discovery_collection_load_failed),
                    onRetry = { viewModel.onEvent(BrowseFeedCollectionScreenEvent.RetryCollectionRead) },
                )

                is BrowseFeedCollectionContent.Ready -> {
                    if (content.readFailed) {
                        DiscoveryReadRetryRow(
                            message = stringResource(stringRes.discovery_collection_load_failed),
                            onRetry = { viewModel.onEvent(BrowseFeedCollectionScreenEvent.RetryCollectionRead) },
                        )
                    }
                    val collection = content.collection
                    val showSearchHint = state.searchQuery.trim().length in 1 until DISCOVERY_SEARCH_MIN_LENGTH
                    DiscoveryFeedPagingList(
                        feeds = feeds,
                        listState = listState,
                        pendingImportIds = state.pendingImportIds,
                        feedback = discoveryPagingFeedback(
                            hasRows = feeds.itemCount > 0,
                            searching = state.searchQuery.trim().length >= DISCOVERY_SEARCH_MIN_LENGTH,
                            loadStates = feeds.loadState.source,
                        ),
                        onClearSearch = { viewModel.onEvent(BrowseFeedCollectionScreenEvent.OnSearchQueryChanged("")) },
                        onAddFeed = {
                            viewModel.onEvent(BrowseFeedCollectionScreenEvent.OnAddFeed(it))
                        },
                        onFeedClick = {
                            viewModel.onEvent(
                                BrowseFeedCollectionScreenEvent.OnFeedClick(
                                    it,
                                ),
                            )
                        },
                        header = {
                            if (state.searchQuery.trim().length < DISCOVERY_SEARCH_MIN_LENGTH) {
                                stickyHeader {
                                    DPSectionDivider {
                                        DPTextView(
                                            modifier = Modifier.fillMaxWidth().padding(
                                                horizontal = LocalDPSpacing.current.lg,
                                                vertical = LocalDPSpacing.current.sm,
                                            ),
                                            text = collection.title,
                                            variant = DPTextViewVariant.TitleLargeEmphasized,
                                        )
                                    }
                                }
                                item(collection.id.value) {
                                    collection.description?.takeIf(String::isNotBlank)
                                        ?.let { DiscoveryMessage(it) }
                                }
                            }
                            if (showSearchHint) {
                                item { DiscoveryMessage(stringResource(stringRes.post_search_minimum_length)) }
                            }
                        },
                    )
                }
            }
        }
        state.selectedFeedDetails?.let { feed ->
            DiscoveryFeedDetailsBottomSheet(
                feed = feed,
                pending = feed.id in state.pendingImportIds,
                onAddFeed = { viewModel.onEvent(BrowseFeedCollectionScreenEvent.OnAddFeed(feed.id)) },
                onDismissRequest = { viewModel.onEvent(BrowseFeedCollectionScreenEvent.OnClearSelectedFeed) },
            )
        }
    }
}
