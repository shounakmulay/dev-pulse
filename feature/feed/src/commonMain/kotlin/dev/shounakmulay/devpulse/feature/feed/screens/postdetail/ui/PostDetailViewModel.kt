package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui

import dev.shounakmulay.devpulse.core.common.extensions.onEachSuccess
import dev.shounakmulay.devpulse.core.domain.feed.posts.GetPostContentUseCase
import dev.shounakmulay.devpulse.core.domain.feed.posts.GetPostDetailUseCase
import dev.shounakmulay.devpulse.core.domain.feed.posts.GetRssEncodedContentUseCase
import dev.shounakmulay.devpulse.core.domain.feed.posts.SetPostBookmarkedUseCase
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.post.RssFeedPostContentType
import dev.shounakmulay.devpulse.core.domain.settings.content.SetContentTextSettingFontScaleUseCase
import dev.shounakmulay.devpulse.core.domain.settings.content.SetContentTextSettingLineHeightScaleUseCase
import dev.shounakmulay.devpulse.core.ui.event.EventHandler
import dev.shounakmulay.devpulse.core.ui.viewmodel.MviViewModel
import dev.shounakmulay.devpulse.feature.feed.interactor.post.PostInteractor
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.PostDetailScreenSection
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.ReaderBody
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.toReaderBody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class PostDetailViewModel(
    private val postId: UUID,
    private val postInteractor: PostInteractor,
    private val getPostDetailUseCase: GetPostDetailUseCase,
    private val getPostContentUseCase: GetPostContentUseCase,
    private val getRssEncodedContentUseCase: GetRssEncodedContentUseCase,
    private val setPostBookmarkedUseCase: SetPostBookmarkedUseCase,
    private val setContentTextSettingFontScaleUseCase: SetContentTextSettingFontScaleUseCase,
    private val setContentTextSettingLineHeightScaleUseCase: SetContentTextSettingLineHeightScaleUseCase,
) : MviViewModel<PostDetailScreenState, PostDetailScreenEffect>(PostDetailScreenState()),
    EventHandler<PostDetailScreenEvent> {

    override fun createStateSerializer() = PostDetailScreenState.serializer()

    override fun bindStateSources(stateSubscriptionScope: CoroutineScope) {
        if (state.value.extractedBody == ReaderBody.Loading) {
            stateSubscriptionScope.launch {
                val body = getPostContentUseCase(postId, type = RssFeedPostContentType.MARKDOWN).toReaderBody()
                setState { copy(extractedBody = body) }
            }
        }
        if (state.value.rssBody == ReaderBody.Loading) {
            stateSubscriptionScope.launch {
                val body = getRssEncodedContentUseCase(postId, type = RssFeedPostContentType.RSS_MARKDOWN).toReaderBody()
                setState { copy(rssBody = body) }
            }
        }
        getPostDetailUseCase(postId)
            .onEachSuccess { postWithFeedIdentity ->
                if (postWithFeedIdentity == null) return@onEachSuccess
                setState {
                    copy(
                        isLoading = false,
                        post = postInteractor.toUIFeedPost(postWithFeedIdentity),
                    )
                }
            }
            .launchIn(stateSubscriptionScope)
    }

    override fun onEvent(event: PostDetailScreenEvent) {
        when (event) {
            is PostDetailScreenEvent.OpenInBrowser -> intent {
                val target = postInteractor.getBrowserOpeningTarget(event.url)
                postEffect(PostDetailScreenEffect.OpenInBrowser(target))
            }

            is PostDetailScreenEvent.ContentAvailable -> onContentAvailable(event.section)

            is PostDetailScreenEvent.SetPostRead -> setPostRead(event.postId, event.isRead)

            is PostDetailScreenEvent.SetPostBookmarked -> setPostBookmarked(event)

            is PostDetailScreenEvent.OnSectionSelected -> onSectionSelected(event.section)

            is PostDetailScreenEvent.SetContentLineHeightScale -> setContentLineHeightScale(event.scale)

            is PostDetailScreenEvent.SetContentTextScale -> setContentTextScale(event.scale)
        }
    }

    private fun onContentAvailable(section: PostDetailScreenSection) {
        intent {
            var shouldMarkRead = false
            reduce {
                shouldMarkRead = state.post != null && state.autoReadPending &&
                    state.selectedSection == section &&
                    (state.selectedBody as? ReaderBody.Readable)?.hasReadableText == true
                if (shouldMarkRead) {
                    state.copy(autoReadPending = false)
                } else {
                    state
                }
            }
            if (shouldMarkRead) {
                postInteractor.setPostRead(postId = postId, isRead = true)
            }
        }
    }

    private fun setPostRead(postId: UUID, isRead: Boolean) {
        intent {
            if (postId != this@PostDetailViewModel.postId) return@intent
            reduce { state.copy(autoReadPending = false) }
            postInteractor.setPostRead(postId = postId, isRead = isRead)
        }
    }

    private fun setPostBookmarked(event: PostDetailScreenEvent.SetPostBookmarked) {
        intent {
            setPostBookmarkedUseCase(postId, event.bookmarked)
        }
    }

    private fun setContentTextScale(scale: Float) {
        intent {
            setContentTextSettingFontScaleUseCase(scale)
        }
    }

    private fun setContentLineHeightScale(scale: Float) {
        intent {
            setContentTextSettingLineHeightScaleUseCase(scale)
        }
    }

    private fun onSectionSelected(section: PostDetailScreenSection) {
        setState {
            copy(
                selectedSection = section,
            )
        }
    }
}
