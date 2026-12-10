package dev.shounakmulay.devpulse.core.data.feed.repository

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import dev.shounakmulay.devpulse.core.common.coroutines.safeRunCatching
import dev.shounakmulay.devpulse.core.data.db.dao.FeedDao
import dev.shounakmulay.devpulse.core.data.db.dao.FeedUserStateDao
import dev.shounakmulay.devpulse.core.data.db.query.FtsQuerySanitizer
import dev.shounakmulay.devpulse.core.data.feed.mapper.RssFeedMapper
import dev.shounakmulay.devpulse.core.data.feed.mapper.UuidMapper
import dev.shounakmulay.devpulse.core.data.feed.parser.xml.opml.OpmlParser
import dev.shounakmulay.devpulse.core.data.feed.parser.xml.opml.model.ParsedOpmlDocument
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.domain.models.feed.OpmlFeedImportData
import dev.shounakmulay.devpulse.core.domain.models.feed.RssFeed
import dev.shounakmulay.devpulse.core.domain.models.feed.RssFeedIdentity
import dev.shounakmulay.devpulse.core.domain.models.feed.RssFeedQueueEntry
import dev.shounakmulay.devpulse.core.domain.models.feed.RssFeedSearchResult
import dev.shounakmulay.devpulse.core.domain.models.feed.RssFeedWithUserState
import dev.shounakmulay.devpulse.core.domain.models.raw.parsed.ParsedFeed
import dev.shounakmulay.devpulse.core.network.DevPulseNetworkClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

@Factory(binds = [FeedRepository::class])
internal class FeedRepositoryImpl(
    private val feedImportFallbackParser: FeedImportFallbackParser,
    private val opmlParser: OpmlParser,
    private val networkClient: DevPulseNetworkClient,
    private val feedDao: FeedDao,
    private val feedUserStateDao: FeedUserStateDao,
    private val rssFeedMapper: RssFeedMapper,
    private val uuidMapper: UuidMapper,
    private val ftsQuerySanitizer: FtsQuerySanitizer,
) : FeedRepository {
    override suspend fun upsertFeed(feed: RssFeed) {
        feedDao.upsertFeed(rssFeedMapper.toLocalRssFeed(feed))
    }

    override fun getFeedsListFlow(pagingConfig: PagingConfig): Flow<PagingData<RssFeedWithUserState>> = Pager(
        config = pagingConfig,
        pagingSourceFactory = {
            feedDao.getFeedPagingSource()
        },
    )
        .flow
        .map { pagingData ->
            pagingData.map { localRssFeed ->
                rssFeedMapper.toRssFeed(localRssFeed)
            }
        }

    override fun searchFeeds(
        query: String,
        snippetLength: Int,
    ): Flow<PagingData<RssFeedSearchResult>> {
        val sanitizedQuery = ftsQuerySanitizer.sanitize(query.trim())
        if (query.trim().length < 3 || sanitizedQuery.isBlank()) {
            val endOfPagination = LoadState.NotLoading(endOfPaginationReached = true)
            return flowOf(
                PagingData.empty(
                    sourceLoadStates = LoadStates(
                        refresh = LoadState.NotLoading(endOfPaginationReached = false),
                        prepend = endOfPagination,
                        append = endOfPagination,
                    ),
                ),
            )
        }
        return Pager(
            config = PagingConfig(pageSize = 20),
            pagingSourceFactory = {
                feedDao.searchFeeds(query = sanitizedQuery, snippetLength = snippetLength)
            },
        ).flow.map {
            it.map(rssFeedMapper::toRssFeedSearchResult)
        }
    }

    override fun getPinnedFeedFlow(pagingConfig: PagingConfig): Flow<PagingData<RssFeedWithUserState>> = Pager(
        config = pagingConfig,
        pagingSourceFactory = {
            feedDao.getPinnedFeedPagingSource()
        },
    )
        .flow
        .map { pagingData ->
            pagingData.map { localRssFeed ->
                rssFeedMapper.toRssFeed(localRssFeed)
            }
        }

    override fun getFeed(id: UUID): Flow<RssFeedWithUserState> = feedDao.observeFeed(uuidMapper.fromUuid(id))
        .map(rssFeedMapper::toRssFeed)

    override fun getPinnedAndRecentFeeds(maxCount: Int): Flow<List<RssFeedWithUserState>> = feedDao.getPinnedAndRecentFeeds(maxCount).map {
        it.map { feed ->
            rssFeedMapper.toRssFeed(feed)
        }
    }

    override suspend fun extractOpmlFeeds(opml: String): List<OpmlFeedImportData> = opmlParser.parse(opml.iterator()).toImportData()

    override suspend fun extractOpmlFeedsFromUrl(url: String): List<OpmlFeedImportData> = opmlParser.parse(networkClient.get(url).bodyAsText().iterator()).toImportData()

    private fun ParsedOpmlDocument?.toImportData(): List<OpmlFeedImportData> = this?.feeds.orEmpty().map { feed ->
        OpmlFeedImportData(
            url = feed.xmlUrl,
            name = feed.title ?: feed.text,
        )
    }

    override suspend fun fetchRssFeed(entry: RssFeedQueueEntry): ParsedFeed = feedImportFallbackParser.import(entry)

    override suspend fun deleteFeed(id: UUID) {
        feedDao.deleteFeeds(listOf(uuidMapper.fromUuid(id)))
    }

    override suspend fun setFeedPinned(id: UUID, pinned: Boolean): Result<Unit> = safeRunCatching {
        feedUserStateDao.setPinned(feedId = uuidMapper.fromUuid(id), pinned = pinned)
    }

    override suspend fun getFeedIdentityBySourceUrl(url: String): RssFeedIdentity? = feedDao.getFeedIdentityBySourceUrl(url)?.let {
        rssFeedMapper.toRssIdentity(it)
    }
}
