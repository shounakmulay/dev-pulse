package dev.shounakmulay.devpulse.bridge.markdownconverter

import dev.shounakmulay.devpulse.core.common.coroutines.DispatcherProvider
import io.xberg.htmltomarkdown.HtmlToMarkdown
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Factory

@Factory
class JvmHtmlToMarkdownConverter(
    private val dispatcherProvider: DispatcherProvider,
) : HtmlToMarkdownConverter {
    override suspend fun convert(html: String): String? = withContext(dispatcherProvider.defaultDispatcher) {
        val result = HtmlToMarkdown.convert(html)
        result.content
    }
}
