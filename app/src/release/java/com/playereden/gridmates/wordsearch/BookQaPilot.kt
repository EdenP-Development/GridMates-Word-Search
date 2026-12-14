package com.playereden.gridmates.wordsearch

import android.content.Context
import com.playereden.gridmates.wordsearch.core.WoodlandBetaCatalog
import com.playereden.gridmates.wordsearch.core.BookAlbumProgress
import com.playereden.gridmates.wordsearch.core.BookAlbumRules
import com.playereden.gridmates.wordsearch.core.BookCatalog
import com.playereden.gridmates.wordsearch.core.BookLibraryProgress
import com.playereden.gridmates.wordsearch.core.BookPageAward

/**
 * RELEASE BUILD: only the pinned, editorially reviewed Woodland edition.
 * QA preview books remain excluded.
 */
internal object BookQaPilot {
    const val enabled = true
    const val publicEdition = true
    val editorialBookIds = emptySet<String>()
    fun catalog(): BookCatalog = WoodlandBetaCatalog.catalog
    @Suppress("UNUSED_PARAMETER")
    fun catalog(context: Context): BookCatalog = catalog()
    @Suppress("UNUSED_PARAMETER")
    fun appendChapterPreview(context: Context, legacy: BookCatalog): BookCatalog = legacy
    @Suppress("UNUSED_PARAMETER")
    fun appendVarietyPreview(context: Context, legacy: BookCatalog): BookCatalog = legacy
    @Suppress("UNUSED_PARAMETER")
    fun bookAlbums(
        catalog: BookCatalog,
        shelf: BookShelfPresentation,
        journal: BookLibraryProgress?,
        awards: List<BookPageAward>
    ): Map<String, BookAlbumProgress> = catalog.books.mapNotNull {
        BookAlbumRules.originalEdition(catalog, it.id, journal, awards)
    }.associateBy { it.bookId }
}
