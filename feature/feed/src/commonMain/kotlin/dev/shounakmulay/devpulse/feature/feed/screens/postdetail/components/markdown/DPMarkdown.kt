package dev.shounakmulay.devpulse.feature.feed.screens.postdetail.components.markdown

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutBoundsHolder
import androidx.compose.ui.layout.layoutBounds
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.mikepenz.markdown.annotator.annotatorSettings
import com.mikepenz.markdown.compose.MarkdownElement
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownTable
import com.mikepenz.markdown.compose.elements.MarkdownTableHeader
import com.mikepenz.markdown.compose.elements.MarkdownTableRow
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.markdownPadding
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPDarkTheme
import dev.shounakmulay.devpulse.core.designsystem.theme.LocalDPSpacing
import dev.shounakmulay.devpulse.core.designsystem.theme.monoFontFamily
import dev.shounakmulay.devpulse.core.ui.content.ContentTextContainer
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes
import org.intellij.markdown.MarkdownElementTypes

@Composable
internal fun DPMarkdownContent(
    state: State.Success,
    header: LazyListScope.() -> Unit,
    listState: LazyListState,
    onImageClick: (link: String) -> Unit,
    onReadableTextVisible: () -> Unit,
) {
    val viewport = remember { LayoutBoundsHolder() }
    val latestOnReadableTextVisible = rememberUpdatedState(onReadableTextVisible)
    val readableTextModifier = remember(viewport) {
        Modifier.onVisibilityChanged(minFractionVisible = 0f, viewportBounds = viewport) { visible ->
            if (visible) latestOnReadableTextVisible.value()
        }
    }
    val components = remember(onImageClick, readableTextModifier) {
        markdownComponents(
            codeBlock = {
                val darkTheme = LocalDPDarkTheme.current
                MarkdownHighlightedCodeBlock(
                    content = it.content,
                    node = it.node,
                    style = it.typography.code,
                    highlightsBuilder = remember(darkTheme) {
                        Highlights.Builder()
                            .theme(SyntaxThemes.default(darkMode = darkTheme))
                    },
                    showHeader = true,
                )
            },
            table = { model ->
                MarkdownTable(
                    content = model.content,
                    node = model.node,
                    style = model.typography.text,
                    annotatorSettings = annotatorSettings(),
                    headerBlock = { content, header, tableWidth, style ->
                        MarkdownTableHeader(
                            content = content,
                            header = header,
                            tableWidth = tableWidth,
                            style = style,
                            maxLines = Int.MAX_VALUE,
                            overflow = TextOverflow.Clip,
                            annotatorSettings = annotatorSettings(),
                        )
                    },
                    rowBlock = { content, row, tableWidth, style ->
                        MarkdownTableRow(
                            content = content,
                            header = row,
                            tableWidth = tableWidth,
                            style = style,
                            maxLines = Int.MAX_VALUE,
                            overflow = TextOverflow.Clip,
                            annotatorSettings = annotatorSettings(),
                        )
                    },
                )
            },
            codeFence = {
                val darkTheme = LocalDPDarkTheme.current
                MarkdownHighlightedCodeFence(
                    content = it.content,
                    node = it.node,
                    style = it.typography.code,
                    highlightsBuilder = remember(darkTheme) {
                        Highlights.Builder()
                            .theme(SyntaxThemes.default(darkMode = darkTheme))
                    },
                    showHeader = true,
                )
            },
            paragraph = {
                SplitMarkdownParagraph(
                    content = it.content,
                    node = it.node,
                    readableTextModifier = readableTextModifier,
                    onImageClick = onImageClick,
                )
            },
            image = {
                MDImage(it.content, it.node, onImageClick = onImageClick)
            },
        )
    }
    SelectionContainer {
        ContentTextContainer {
            Markdown(
                modifier = Modifier.fillMaxSize(),
                state = state,
                imageTransformer = CoilMarkdownTransformer,
                padding = markdownPadding(block = LocalDPSpacing.current.md),
                typography = markdownTypography(
                    h1 = MaterialTheme.typography.displaySmall,
                    h2 = MaterialTheme.typography.headlineLarge,
                    h3 = MaterialTheme.typography.headlineMedium,
                    h4 = MaterialTheme.typography.headlineSmall,
                    h5 = MaterialTheme.typography.titleLarge,
                    h6 = MaterialTheme.typography.titleMedium,
                    textLink =
                    TextLinkStyles(
                        MaterialTheme.typography.bodyLarge
                            .copy(
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            .toSpanStyle(),
                    ),
                    code = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFontFamily()),
                    inlineCode = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = monoFontFamily(),
                        fontSize = TextUnit.Unspecified,
                    ),
                ),
                components = components,
                success = { state, components, modifier ->
                    val nodes = remember(state.node) { state.node.children }
                    LazyColumn(
                        modifier = modifier.fillMaxWidth().layoutBounds(viewport),
                        state = listState,
                    ) {
                        header()
                        items(
                            items = nodes,
                            key = { node -> node.startOffset },
                            contentType = { node -> node.type },
                        ) { node ->
                            val textVisibility = if (
                                node.type != MarkdownElementTypes.PARAGRAPH && node.hasReadableText(state.content)
                            ) {
                                readableTextModifier
                            } else {
                                Modifier
                            }
                            Box(modifier = Modifier.padding(horizontal = LocalDPSpacing.current.lg).then(textVisibility)) {
                                MarkdownElement(
                                    node = node,
                                    components = components,
                                    content = state.content,
                                    includeSpacer = true,
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}
