package dev.shounakmulay.devpulse.bridge.markdownconverter

import dev.shounakmulay.devpulse.core.common.coroutines.DispatcherProvider
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Factory

@Factory
class AppleHtmlToMarkdownConverter(
    private val dispatcherProvider: DispatcherProvider,
) : HtmlToMarkdownConverter {
    override suspend fun convert(html: String): String? = withContext(dispatcherProvider.defaultDispatcher) {
        val converter = checkNotNull(nativeHtmlToMarkdownConverter)
        checkNotNull(converter.convert(html)) { "HTML to Markdown conversion failed" }
    }
}

interface HtmlToMarkdownConverterProtocol {
    fun convert(html: String): String?
}

private var nativeHtmlToMarkdownConverter: HtmlToMarkdownConverterProtocol? = null

fun setNativeHtmlToMarkdownConverter(converter: HtmlToMarkdownConverterProtocol) {
    nativeHtmlToMarkdownConverter = converter
}
