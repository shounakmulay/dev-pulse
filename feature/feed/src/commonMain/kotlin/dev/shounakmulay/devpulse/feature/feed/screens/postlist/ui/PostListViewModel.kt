package dev.shounakmulay.devpulse.feature.feed.screens.postlist.ui

import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import dev.shounakmulay.devpulse.core.common.extensions.onEachSuccess
import dev.shounakmulay.devpulse.core.domain.feed.posts.SetPostBookmarkedUseCase
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostFilter
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostSort
import dev.shounakmulay.devpulse.core.domain.settings.feed.ObserveFeedPostListItemVariantUseCase
import dev.shounakmulay.devpulse.core.ui.event.EventHandler
import dev.shounakmulay.devpulse.core.ui.viewmodel.MviViewModel
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.debouncedArticleSearch
import dev.shounakmulay.devpulse.feature.feed.interactor.post.PostInteractor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class PostListViewModel(
    postSortAndFiltersFlow: Flow<Pair<RssPostSort?, List<RssPostFilter>>>,
    private val postInteractor: PostInteractor,
    private val setPostBookmarkedUseCase: SetPostBookmarkedUseCase,
    private val observeFeedPostListItemVariantUseCase: ObserveFeedPostListItemVariantUseCase,
) : MviViewModel<PostListScreenState, PostListScreenEffect>(
    PostListScreenState(),
),
    EventHandler<PostListScreenEvent> {

    override fun createStateSerializer() = PostListScreenState.serializer()

    init {
        observeFeedPostListItemVariantUseCase()
            .onEachSuccess { variant ->
                if (variant != null) {
                    setState { copy(feedPostListItemVariant = variant) }
                }
            }
            .launchIn(viewModelScope)
    }

    internal val articleSearch = state.map { it.searchQuery }
        .debouncedArticleSearch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    val posts = postInteractor.getPostsWithFilterAndSort(
        filerAndSortFlow = combine(postSortAndFiltersFlow, articleSearch) { (sort, filters), search ->
            sort to buildList {
                addAll(filters.filterNot { it is RssPostFilter.SearchText })
                search?.let { add(RssPostFilter.SearchText(it)) }
            }
        },
    ).cachedIn(viewModelScope)

    private fun setPostRead(postId: UUID, isRead: Boolean) {
        intent {
            postInteractor.setPostRead(postId = postId, isRead = isRead)
        }
    }

    override fun onEvent(event: PostListScreenEvent) {
        when (event) {
            is PostListScreenEvent.OpenInBrowser -> intent {
                postEffect(PostListScreenEffect.OpenInBrowser(postInteractor.getBrowserOpeningTarget(event.url)))
            }

            is PostListScreenEvent.SetPostRead -> setPostRead(event.postId, event.isRead)

            is PostListScreenEvent.OnSearchQueryChanged -> onSearchQueryChanged(event)

            is PostListScreenEvent.OnPostBookmarkChanged -> onPostBookmarkChanged(
                postId = event.postId,
                bookmarked = event.bookmarked,
            )
        }
    }

    private fun onSearchQueryChanged(event: PostListScreenEvent.OnSearchQueryChanged) {
        blockingSetState {
            copy(searchQuery = event.query)
        }
    }

    private fun onPostBookmarkChanged(postId: UUID, bookmarked: Boolean) {
        viewModelScope.launch {
            setPostBookmarkedUseCase(id = postId, bookmarked = bookmarked)
        }
    }
}
