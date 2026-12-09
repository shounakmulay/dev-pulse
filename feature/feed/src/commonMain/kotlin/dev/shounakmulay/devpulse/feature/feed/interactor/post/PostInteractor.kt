package dev.shounakmulay.devpulse.feature.feed.interactor.post

import androidx.paging.PagingData
import androidx.paging.map
import dev.shounakmulay.devpulse.core.common.coroutines.DispatcherProvider
import dev.shounakmulay.devpulse.core.common.extensions.ifNullOrBlank
import dev.shounakmulay.devpulse.core.domain.feed.feed.GetRecentFeedItemsUseCase
import dev.shounakmulay.devpulse.core.domain.feed.posts.GetPaginatedFeedPostsUseCase
import dev.shounakmulay.devpulse.core.domain.feed.posts.SetPostReadUseCase
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.contentSettings.BrowserOpeningTarget
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostFilter
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostSort
import dev.shounakmulay.devpulse.core.domain.models.post.RssPostWithFeedIdentityAndSearch
import dev.shounakmulay.devpulse.core.domain.settings.content.GetBrowserOpeningTargetUseCase
import dev.shounakmulay.devpulse.core.logging.log.DPLog
import dev.shounakmulay.devpulse.core.navigation.Screen
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.core.ui.datetime.DateTimeStringConverter
import dev.shounakmulay.devpulse.core.ui.text.TextResource
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticleListQuery
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.ArticlePageItem
import dev.shounakmulay.devpulse.feature.feed.components.articlelist.articlePages
import dev.shounakmulay.devpulse.feature.feed.interactor.feed.FeedInteractor
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPostSearchHighlights
import dev.shounakmulay.devpulse.feature.feed.model.UIPostSort
import dev.shounakmulay.devpulse.feature.feed.text.parseFtsHighlightedText
import devpulse.core.resources.generated.resources.newest
import devpulse.core.resources.generated.resources.oldest
import devpulse.core.resources.generated.resources.title_a_z
import devpulse.core.resources.generated.resources.title_z_a
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import kotlin.time.Instant

@Factory
class PostInteractor(
    private val feedInteractor: FeedInteractor,
    private val getRecentFeedItemsUseCase: GetRecentFeedItemsUseCase,
    private val getPaginatedFeedPostsUseCase: GetPaginatedFeedPostsUseCase,
    private val dispatcherProvider: DispatcherProvider,
    private val dateTimeStringConverter: DateTimeStringConverter,
    private val setPostReadUseCase: SetPostReadUseCase,
    private val getBrowserOpeningTargetUseCase: GetBrowserOpeningTargetUseCase,
) {
    companion object {
        fun getDefaultFiltersFor(screen: Screen): ImmutableList<RssPostFilter> = when (screen) {
            is Screen.Tabs.Feed.FeedDetail -> listOf(
                RssPostFilter.ReadStatus(null),
                RssPostFilter.Bookmarked(null),
                RssPostFilter.PublishedRange(),
            )

            else -> listOf(
                RssPostFilter.FeedIds(emptySet()),
                RssPostFilter.ReadStatus(null),
                RssPostFilter.Bookmarked(null),
                RssPostFilter.PublishedRange(),
            )
        }.sortedWith(
            compareBy<RssPostFilter> {
                it.isEmpty()
            }.thenBy {
                it.order()
            },
        ).toImmutableList()

        val DEFAULT_SORT_OPTIONS: ImmutableList<UIPostSort> by lazy {
            RssPostSort.entries.map {
                val nameRes = when (it) {
                    RssPostSort.PublishedNewest -> stringRes.newest
                    RssPostSort.PublishedOldest -> stringRes.oldest
                    RssPostSort.TitleAtoZ -> stringRes.title_a_z
                    RssPostSort.TitleZtoA -> stringRes.title_z_a
                }
                UIPostSort(
                    name = TextResource.fromStringRes(nameRes),
                    selected = it == RssPostSort.PublishedNewest,
                    sort = it,
                )
            }.toImmutableList()
        }
    }

    suspend fun getBrowserOpeningTarget(url: String): BrowserOpeningTarget = getBrowserOpeningTargetUseCase(url).onFailure {
        DPLog.e(tag = "PostInteractor", throwable = it) { "Couldn't read browser opening preference" }
    }.getOrNull() ?: BrowserOpeningTarget.External(url)

    suspend fun setPostRead(postId: UUID, isRead: Boolean) {
        setPostReadUseCase(id = postId, isRead = isRead).onFailure {
            DPLog.e(tag = "PostInteractor", throwable = it) { "Couldn't update post read status" }
        }
    }

    fun getRecentArticlesFlow(): Flow<ImmutableList<UIFeedPost>> = getRecentFeedItemsUseCase().map { feedItems ->
        feedItems.map {
            toUIFeedPost(it)
        }.toImmutableList()
    }.flowOn(dispatcherProvider.defaultDispatcher)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getPostsWithFilterAndSort(
        filerAndSortFlow: Flow<Pair<RssPostSort?, List<RssPostFilter>>>,
    ): Flow<PagingData<UIFeedPost>> = filerAndSortFlow.flatMapLatest { (sort, filters) ->
        getPosts(filters, sort ?: RssPostSort.PublishedNewest)
    }

    internal fun getArticlePages(
        queries: Flow<ArticleListQuery>,
        feedId: UUID? = null,
    ): Flow<PagingData<ArticlePageItem<UIFeedPost>>> = queries.articlePages { query ->
        getPosts(
            filters = buildList {
                feedId?.let { add(RssPostFilter.FeedIds(setOf(it))) }
                addAll(query.filters)
                query.search?.let { add(RssPostFilter.SearchText(it)) }
            },
            sort = query.sort,
        )
    }

    private fun getPosts(
        filters: List<RssPostFilter>,
        sort: RssPostSort,
    ): Flow<PagingData<UIFeedPost>> = getPaginatedFeedPostsUseCase(filters, sort)
        .map { pagingData -> pagingData.map(::toUIFeedPost) }
        .flowOn(dispatcherProvider.defaultDispatcher)

    fun toUIFeedPost(postWithFeedIdentity: RssPostWithFeedIdentityAndSearch): UIFeedPost {
        val (post, feedIdentity) = postWithFeedIdentity
        val uiFeedIdentity = feedInteractor.toUIFeed(feedIdentity, postWithFeedIdentity.feedState)
        val title = post.title.ifNullOrBlank {
            uiFeedIdentity.title
        }
        val imageUrl = listOf(
            post.image,
            post.rawMediaContent?.url,
            post.rawEnclosure?.url,
        ).firstOrNull { !it.isNullOrBlank() }

        val summary = listOf(
            post.description,
            post.content,
        ).firstOrNull { !it.isNullOrBlank() }

        val publishedText = post.publishedAtMillis.let {
            dateTimeStringConverter.getTimeElapsedOrDateString(
                Instant.fromEpochMilliseconds(
                    it,
                ),
            )
        }
        val createAt = dateTimeStringConverter.getTimeElapsedOrDateString(
            Instant.fromEpochMilliseconds(
                post.createdAtMillis,
            ),
        )
        return UIFeedPost(
            id = post.id,
            title = title,
            sourceName = uiFeedIdentity.title,
            sourceUrl = post.sourceUrl,
            articleUrl = post.link,
            publishedText = publishedText,
            imageUrl = imageUrl,
            summary = summary,
            bookmarked = postWithFeedIdentity.postState.bookmarked,
            isRead = postWithFeedIdentity.postState.isRead,
            createdAt = createAt,
            feed = feedInteractor.toUIFeed(feedIdentity, postWithFeedIdentity.feedState),
            search = postWithFeedIdentity.search?.let { search ->
                UIFeedPostSearchHighlights(
                    highlightedTitle = search.highlightedTitle?.let(::parseFtsHighlightedText),
                    highlightedDescription = search.highlightedDescription?.let(::parseFtsHighlightedText),
                    highlightedContent = search.highlightedContent?.let(::parseFtsHighlightedText),
                )
            },
        )
    }
}
