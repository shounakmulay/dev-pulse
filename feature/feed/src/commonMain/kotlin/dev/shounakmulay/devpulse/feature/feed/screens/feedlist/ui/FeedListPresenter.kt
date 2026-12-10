package dev.shounakmulay.devpulse.feature.feed.screens.feedlist.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedListPages
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedListSource
import dev.shounakmulay.devpulse.feature.feed.model.UIFeed
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

internal class FeedListPresenter(mainContext: CoroutineContext = Dispatchers.Main) : PagingDataPresenter<UIFeed>(mainContext) {
    private lateinit var collectingSource: FeedListSource

    var items by mutableStateOf(snapshot())
        private set

    var presentedSource by mutableStateOf<FeedListSource?>(null)
        private set

    suspend fun collectPages(pages: FeedListPages) {
        collectingSource = pages.source
        collectFrom(pages.data)
    }

    override suspend fun presentPagingDataEvent(event: PagingDataEvent<UIFeed>) {
        items = snapshot()
        if (event is PagingDataEvent.Refresh) {
            presentedSource = collectingSource
        }
    }
}
