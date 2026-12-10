package dev.shounakmulay.devpulse.feature.feed.screens.browsefeed.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.components.DPIconButton
import dev.shounakmulay.devpulse.core.designsystem.components.DPSearchTopAppBar
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.navigation.Navigator
import dev.shounakmulay.devpulse.core.navigation.Screen
import dev.shounakmulay.devpulse.core.navigation.Screen.Tabs.Feed
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.core.ui.button.DPBackNavigationIconButton
import dev.shounakmulay.devpulse.core.ui.feedback.LocalSnackbarController
import dev.shounakmulay.devpulse.core.ui.grid.adaptiveRowsCount
import dev.shounakmulay.devpulse.core.ui.text.resolve
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DISCOVERY_SEARCH_MIN_LENGTH
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryCollectionShelf
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryFeedDetailsBottomSheet
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryFeedPagingList
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryReadFailure
import dev.shounakmulay.devpulse.feature.feed.components.discovery.DiscoveryReadRetryRow
import dev.shounakmulay.devpulse.feature.feed.components.discovery.discoveryPagingFeedback
import dev.shounakmulay.devpulse.feature.feed.model.UIDiscoveryFeed
import devpulse.core.resources.generated.resources.discovery_catalog_empty
import devpulse.core.resources.generated.resources.discovery_catalog_load_failed
import devpulse.core.resources.generated.resources.discovery_search_all
import devpulse.core.resources.generated.resources.feed_action_add_a_feed
import devpulse.core.resources.generated.resources.import_feeds
import devpulse.core.resources.generated.resources.post_search_minimum_length
import org.jetbrains.compose.resources.stringResource
import dev.shounakmulay.devpulse.core.ui.screen.Screen as MviScreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BrowseFeedsScreen(
    viewModel: BrowseFeedsViewModel,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val results = viewModel.feeds.collectAsLazyPagingItems()
    val normalListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val snackbarController = LocalSnackbarController.current
    val appBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    MviScreen(
        viewModel = viewModel,
        modifier = modifier.nestedScroll(appBarScrollBehavior.nestedScrollConnection),
        topAppBar = {
            DPSearchTopAppBar(
                scrollBehavior = appBarScrollBehavior,
                placeholder = stringResource(stringRes.discovery_search_all),
                textValue = searchQuery,
                onTextValueChange = {
                    viewModel.onEvent(
                        BrowseFeedsScreenEvent.OnSearchQueryChanged(
                            it,
                        ),
                    )
                },
                navigationIcon = { modifier ->
                    DPBackNavigationIconButton(modifier) { navigator.navigateBack() }
                },
                actions = {
                    DPIconButton(
                        icon = DPIcons.AddLink,
                        contentDescription = stringResource(stringRes.import_feeds),
                        onClick = { navigator.navigate(Feed.AddFeed) },
                    )
                },
            )
        },
        onEffect = {
            when (it) {
                is BrowseFeedsScreenEffect.OpenCollection -> navigator.navigate(
                    Screen.Tabs.Feed.BrowseFeedCollection(
                        it.collectionId,
                    ),
                )

                is BrowseFeedsScreenEffect.ShowToast -> snackbarController.showSnackbar(it.message.resolve())

                else -> viewModel.unhandledEffect(it)
            }
        },
    ) { state ->
        val searchLength = state.searchQuery.trim().length
        when {
            searchLength == 0 -> BrowseFeedCatalog(
                state = state,
                listState = normalListState,
                onEvent = viewModel::onEvent,
                onOpenAddFeed = { navigator.navigate(Feed.AddFeed) },
            )

            searchLength < DISCOVERY_SEARCH_MIN_LENGTH -> BrowseFeedSearchHint()

            else -> BrowseFeedSearchResults(
                state = state,
                results = results,
                listState = searchListState,
                onEvent = viewModel::onEvent,
            )
        }
        state.selectedFeedDetails?.let { feed ->
            DiscoveryFeedDetailsBottomSheet(
                feed = feed,
                pending = feed.id in state.pendingImportIds,
                onAddFeed = { viewModel.onEvent(BrowseFeedsScreenEvent.OnAddFeed(feed.id)) },
                onDismissRequest = { viewModel.onEvent(BrowseFeedsScreenEvent.OnClearSelectedFeed) },
            )
        }
    }
}

@Composable
private fun BrowseFeedSearchHint() {
    DPContentFeedback(
        modifier = Modifier.fillMaxSize(),
        icon = DPIcons.Search,
        title = stringResource(stringRes.post_search_minimum_length),
    )
}

@Composable
private fun BrowseFeedSearchResults(
    state: BrowseFeedsScreenState,
    results: LazyPagingItems<UIDiscoveryFeed>,
    listState: LazyListState,
    onEvent: (BrowseFeedsScreenEvent) -> Unit,
) {
    DiscoveryFeedPagingList(
        feeds = results,
        listState = listState,
        pendingImportIds = state.pendingImportIds,
        feedback = discoveryPagingFeedback(hasRows = results.itemCount > 0, searching = true, loadStates = results.loadState.source),
        onClearSearch = { onEvent(BrowseFeedsScreenEvent.OnSearchQueryChanged("")) },
        onAddFeed = { onEvent(BrowseFeedsScreenEvent.OnAddFeed(it)) },
        onFeedClick = { onEvent(BrowseFeedsScreenEvent.OnFeedClick(it)) },
    )
}

@Composable
private fun BrowseFeedCatalog(
    state: BrowseFeedsScreenState,
    listState: LazyListState,
    onEvent: (BrowseFeedsScreenEvent) -> Unit,
    onOpenAddFeed: () -> Unit,
) {
    if (state.collectionShelves.none { it.feeds.isNotEmpty() }) {
        BrowseFeedCatalogFeedback(
            status = state.catalogStatus,
            onOpenAddFeed = onOpenAddFeed,
            onRetry = { onEvent(BrowseFeedsScreenEvent.RetryCatalogRead) },
        )
    } else {
        BrowseFeedCatalogShelves(state = state, listState = listState, onEvent = onEvent)
    }
}

@Composable
private fun BrowseFeedCatalogFeedback(
    status: DiscoveryCatalogStatus,
    onOpenAddFeed: () -> Unit,
    onRetry: () -> Unit,
) {
    when (status) {
        DiscoveryCatalogStatus.Pending -> Unit

        DiscoveryCatalogStatus.Ready -> DPContentFeedback(
            modifier = Modifier.fillMaxSize(),
            icon = DPIcons.RssFeed,
            title = stringResource(stringRes.discovery_catalog_empty),
            primaryAction = DPFeedbackAction(stringResource(stringRes.feed_action_add_a_feed), onOpenAddFeed),
        )

        DiscoveryCatalogStatus.Failed -> DiscoveryReadFailure(
            modifier = Modifier.fillMaxSize(),
            title = stringResource(stringRes.discovery_catalog_load_failed),
            onRetry = onRetry,
        )
    }
}

@Composable
private fun BrowseFeedCatalogShelves(
    state: BrowseFeedsScreenState,
    listState: LazyListState,
    onEvent: (BrowseFeedsScreenEvent) -> Unit,
) {
    val rowsCount = adaptiveRowsCount()
    val spacing = LocalDPSpacing.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        if (state.catalogStatus == DiscoveryCatalogStatus.Failed) {
            item {
                DiscoveryReadRetryRow(
                    message = stringResource(stringRes.discovery_catalog_load_failed),
                    onRetry = { onEvent(BrowseFeedsScreenEvent.RetryCatalogRead) },
                )
            }
        }
        state.collectionShelves.forEach { shelf ->
            DiscoveryCollectionShelf(
                shelf = shelf,
                rowsCount = rowsCount,
                pendingImportIds = state.pendingImportIds,
                onViewAll = { onEvent(BrowseFeedsScreenEvent.OnViewAll(it)) },
                onAddFeed = { onEvent(BrowseFeedsScreenEvent.OnAddFeed(it)) },
                onFeedClick = { onEvent(BrowseFeedsScreenEvent.OnFeedClick(it.id)) },
            )
        }
    }
}
