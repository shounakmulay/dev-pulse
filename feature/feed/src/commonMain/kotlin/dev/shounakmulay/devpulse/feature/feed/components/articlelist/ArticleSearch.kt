package dev.shounakmulay.devpulse.feature.feed.components.articlelist

import dev.shounakmulay.devpulse.core.common.flow.debounceSearch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val searchTermCharacter = Regex("[\\p{L}\\p{N}]")

internal fun Flow<String>.debouncedArticleSearch(): Flow<String?> = map { it.trim().takeIf { query -> query.length >= 3 && searchTermCharacter.containsMatchIn(query) } }
    .distinctUntilChanged()
    .debounceSearch()
