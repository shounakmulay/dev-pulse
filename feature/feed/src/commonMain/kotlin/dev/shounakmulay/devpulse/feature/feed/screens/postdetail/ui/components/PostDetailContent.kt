package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.shounakmulay.devpulse.core.designsystem.components.DPContentFeedback
import dev.shounakmulay.devpulse.core.designsystem.components.DPFeedbackAction
import dev.shounakmulay.devpulse.core.designsystem.components.DPIconButton
import dev.shounakmulay.devpulse.core.designsystem.components.DPIconButtonVariant
import dev.shounakmulay.devpulse.core.designsystem.components.DPLinearProgressIndicator
import dev.shounakmulay.devpulse.core.designsystem.components.DPSectionDivider
import dev.shounakmulay.devpulse.core.designsystem.components.DPTextDot
import dev.shounakmulay.devpulse.core.designsystem.components.DPTextView
import dev.shounakmulay.devpulse.core.designsystem.components.DPTextViewVariant
import dev.shounakmulay.devpulse.core.designsystem.icon.DPIcons
import dev.shounakmulay.devpulse.core.designsystem.theme.DPSize
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.domain.models.common.UUID
import dev.shounakmulay.devpulse.core.navigation.scene.listDetail.LocalExpandableDetailPaneContext
import dev.shounakmulay.devpulse.core.resources.stringRes
import dev.shounakmulay.devpulse.core.ui.image.DPFeedImage
import dev.shounakmulay.devpulse.core.ui.image.DPImage
import dev.shounakmulay.devpulse.core.ui.sharing.rememberSharingService
import dev.shounakmulay.devpulse.core.ui.transition.sharedBounds
import dev.shounakmulay.devpulse.feature.feed.components.postRead.PostReadMenu
import dev.shounakmulay.devpulse.feature.feed.model.UIFeedPost
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.components.markdown.DPMarkdownContent
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.PostDetailScreenState
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.PostDetailScreenSection
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.ReaderBody
import dev.shounakmulay.devpulse.feature.feed.screens.postdetail.ui.model.recovery
import devpulse.core.resources.generated.resources.reader_extracted_missing
import devpulse.core.resources.generated.resources.reader_open_web_view
import devpulse.core.resources.generated.resources.reader_read_failed
import devpulse.core.resources.generated.resources.reader_rss_missing
import devpulse.core.resources.generated.resources.reader_view_extracted
import devpulse.core.resources.generated.resources.reader_view_rss
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PostDetailContent(
    state: PostDetailScreenState,
    onReadChanged: (UUID, Boolean) -> Unit = { _, _ -> },
    onContentAvailable: (PostDetailScreenSection) -> Unit,
    listState: LazyListState,
    onBookmarkChanged: (Boolean) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onOpenWebView: (String) -> Unit,
    onSectionSelected: (PostDetailScreenSection) -> Unit,
    onOpenContentTextSettings: () -> Unit,
    onImageClick: (link: String) -> Unit,
    onNavigateToFeed: (UUID) -> Unit,
) {
    val header: LazyListScope.() -> Unit = {
        postDetailContentHeader(
            post = state.post,
            onImageClick = onImageClick,
            onFeedClick = onNavigateToFeed,
        )
        postDetailContentHeaderActions(
            onReadChanged = onReadChanged,
            post = state.post,
            onBookmarkChanged = onBookmarkChanged,
            onOpenInBrowser = onOpenInBrowser,
            onOpenContentTextSettings = onOpenContentTextSettings,
        )
    }

    val section = state.selectedSection
    when (val body = state.selectedBody) {
        is ReaderBody.Readable -> key(section, body) {
            var readableTextVisible by remember { mutableStateOf(false) }
            LaunchedEffect(readableTextVisible, state.post?.id, state.autoReadPending) {
                if (readableTextVisible && state.post != null && state.autoReadPending) onContentAvailable(section)
            }
            DPMarkdownContent(
                state = body.markdown,
                header = header,
                listState = listState,
                onImageClick = onImageClick,
                onReadableTextVisible = { readableTextVisible = true },
            )
        }

        ReaderBody.Loading, ReaderBody.Missing, ReaderBody.Failed -> Column(Modifier.fillMaxSize()) {
            if (body == ReaderBody.Loading) {
                DPLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            LazyColumn(modifier = Modifier.weight(1f), state = listState) {
                header()
                if (body != ReaderBody.Loading) {
                    item {
                        ReaderBodyFeedback(
                            section = section,
                            failed = body == ReaderBody.Failed,
                            publisherUrl = state.post?.articleUrl,
                            onSectionSelected = onSectionSelected,
                            onOpenWebView = onOpenWebView,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderBodyFeedback(
    section: PostDetailScreenSection,
    failed: Boolean,
    publisherUrl: String?,
    onSectionSelected: (PostDetailScreenSection) -> Unit,
    onOpenWebView: (String) -> Unit,
) {
    val recovery = section.recovery(publisherUrl)
    DPContentFeedback(
        icon = if (failed) DPIcons.Failed else DPIcons.Article,
        title = stringResource(
            when {
                failed -> stringRes.reader_read_failed
                section == PostDetailScreenSection.RSS -> stringRes.reader_rss_missing
                else -> stringRes.reader_extracted_missing
            },
        ),
        primaryAction = DPFeedbackAction(
            label = stringResource(
                when (recovery.section) {
                    PostDetailScreenSection.RSS -> stringRes.reader_view_rss
                    PostDetailScreenSection.EXTRACTED -> stringRes.reader_view_extracted
                },
            ),
            onClick = { onSectionSelected(recovery.section) },
        ),
        secondaryAction = recovery.publisherUrl?.let { url ->
            DPFeedbackAction(label = stringResource(stringRes.reader_open_web_view), onClick = { onOpenWebView(url) })
        },
    )
}

private fun LazyListScope.postDetailContentHeaderActions(
    onReadChanged: (UUID, Boolean) -> Unit,
    post: UIFeedPost?,
    onBookmarkChanged: (Boolean) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onOpenContentTextSettings: () -> Unit,
) {
    if (post == null) return
    stickyHeader {
        var menuExpanded by remember(post.id) { mutableStateOf(false) }
        val expandablePaneContext = LocalExpandableDetailPaneContext.current

        DPSectionDivider(shape = RectangleShape) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    vertical = LocalDPSpacing.current.xs,
                    horizontal = LocalDPSpacing.current.xxs,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    Modifier.padding(
                        end = LocalDPSpacing.current.sm,
                    ),
                ) {
                    if (expandablePaneContext != null) {
                        DPIconButton(
                            icon = if (expandablePaneContext.isExpanded) DPIcons.CollapseContent else DPIcons.ExpandContent,
                            contentDescription = "",
                            size = DPSize.Small,
                            onClick = expandablePaneContext.onToggleExpanded,
                        )
                    }
                    DPIconButton(
                        icon = DPIcons.FormatText,
                        variant = DPIconButtonVariant.Tertiary,
                        contentDescription = "",
                        size = DPSize.Small,
                        onClick = onOpenContentTextSettings,
                    )
                }
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .padding(
                            start = LocalDPSpacing.current.sm,
                        ),
                ) {
                    val sharingService = rememberSharingService {
                        // TODO : Show toast
                    }

                    DPIconButton(
                        icon = if (post.bookmarked) DPIcons.BookmarkAdded else DPIcons.BookmarkAddOutline,
                        contentDescription = "",
                        size = DPSize.Small,
                    ) {
                        onBookmarkChanged(!post.bookmarked)
                    }

                    PostReadMenu(
                        post = post,
                        expanded = menuExpanded,
                        onExpandedChange = { menuExpanded = it },
                        onReadChanged = onReadChanged,
                        onShare = {
                            sharingService.share(
                                text = post.title,
                                link = post.articleUrl ?: post.sourceUrl ?: post.sourceName,
                            )
                        },
                        onOpenInBrowser = {
                            post.articleUrl?.let { url -> onOpenInBrowser(url) }
                        },
                    )
                }
            }
        }
    }
}

private fun LazyListScope.postDetailContentHeader(
    post: UIFeedPost?,
    onImageClick: (String) -> Unit,
    onFeedClick: (UUID) -> Unit,
) {
    if (post == null) return
    item("ArticleHeader") {
        Column(Modifier.fillMaxWidth().padding(horizontal = LocalDPSpacing.current.md)) {
            if (!post.imageUrl.isNullOrBlank()) {
                DPImage(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = LocalDPSpacing.current.lg)
                        .clickable {
                            onImageClick(post.imageUrl)
                        }
                        .clip(MaterialTheme.shapes.large)
                        .sharedBounds(
                            key = "Image${post.imageUrl}",
                            clipShape = MaterialTheme.shapes.large,
                        ),
                    url = post.imageUrl,
                    contentScale = ContentScale.FillWidth,
                    contentDescription = "",
                )
            }
            Spacer(Modifier.height(LocalDPSpacing.current.lg))
            DPTextView(
                text = post.title,
                variant = DPTextViewVariant.DisplaySmallEmphasized,
                modifier = Modifier.padding(),
            )
            Spacer(Modifier.height(LocalDPSpacing.current.md))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            onFeedClick(post.feed.id)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DPFeedImage(
                        url = post.feed.websiteImageUrl,
                        initials = post.feed.initials,
                        feedTitle = post.feed.title,
                        modifier = Modifier
                            .size(LocalDPSpacing.current.lg)
                            .clip(CircleShape)
                            .align(Alignment.CenterVertically),
                    )
                    DPTextDot(Modifier.padding(horizontal = LocalDPSpacing.current.sm))
                    DPTextView(
                        text = post.feed.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        variant = DPTextViewVariant.BodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Row(Modifier, horizontalArrangement = Arrangement.End) {
                    DPTextView(
                        text = post.publishedText ?: post.createdAt,
                        variant = DPTextViewVariant.BodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(LocalDPSpacing.current.sm))
        }
    }
}
