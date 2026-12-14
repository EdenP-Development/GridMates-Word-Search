package com.playereden.gridmates.wordsearch

import com.playereden.gridmates.wordsearch.core.BookPageSessionRules
import com.playereden.gridmates.wordsearch.core.BookProgressRules
import com.playereden.gridmates.wordsearch.core.BookPageAddress
import com.playereden.gridmates.wordsearch.core.WoodlandBetaCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * testDebug source only: prevents distributing a QA build whose seeded pages
 * fail their own immutable book hash/target/route checks.
 */
class QaPilotCatalogTest {
    @Test fun everyOriginalWoodlandPageMapsToTheSameReviewedBoard() {
        val original = BookQaPilot.catalog().pages(WoodlandBetaCatalog.LEGACY_BOOK_ID)
        val reviewed = WoodlandBetaCatalog.catalog.pages(WoodlandBetaCatalog.BOOK_ID)
        assertEquals(21, original.size)
        assertEquals(original.size, reviewed.size)
        assertEquals(original.size, WoodlandBetaCatalog.pageMapping.size)
        original.zip(reviewed).forEach { (old, current) ->
            val address = BookPageAddress(WoodlandBetaCatalog.LEGACY_BOOK_ID, old.id)
            assertEquals(BookPageAddress(WoodlandBetaCatalog.BOOK_ID, current.id),
                WoodlandBetaCatalog.pageMapping[address])
            assertEquals(old.id, old.puzzleId, current.puzzleId)
            assertEquals(old.id, old.boardSha256, current.boardSha256)
        }
    }

    @Test fun allThreeExpandedVolumesAndSixtyThreePagesAreActuallyPlayable() {
        assertTrue(BookQaPilot.enabled)
        val catalog = BookQaPilot.catalog()
        assertEquals(3, catalog.books.size)
        assertEquals(
            setOf("Woodland", "Space", "Garden"),
            catalog.books.map { it.title }.toSet()
        )
        assertEquals(63, catalog.books.sumOf { book ->
            catalog.pages(book.id).size
        })
        val puzzleIds = hashSetOf<String>()
        for (book in catalog.books) {
            val seed = when(book.theme.name) { "WOODLAND" -> 171L; "SPACE" -> 281L; else -> 391L }
            val prefix = book.theme.name.lowercase()
            assertEquals("$prefix-qa-volume-one", book.id)
            val pages = catalog.pages(book.id)
            assertEquals(listOf("one", "two", "three").map { "$prefix-qa-page-$it" },
                pages.take(3).map { it.id })
            pages.drop(3).forEachIndexed { offset, page ->
                val chapter = 3 + offset / 3
                val slot = offset % 3
                assertEquals("$prefix-qa-v5-ch$chapter-page${slot + 1}", page.id)
                assertEquals(5, page.generatorVersion)
                assertEquals(seed + chapter * 1000L + slot * 37L, page.seed)
                assertEquals("en-$prefix-v1", page.lexiconVersion)
                assertEquals(page.puzzleId, requireNotNull(page.frozen).puzzle.id)
            }
            pages.take(3).forEachIndexed { index,page ->
                val original=com.playereden.gridmates.wordsearch.core.WordSearchGeneratorV2.generate(
                    book.theme,page.boardSize,page.challenge,seed+index)
                assertEquals(original.id,page.puzzleId)
                assertEquals(com.playereden.gridmates.wordsearch.core.BookBoardDigest.sha256(original),page.boardSha256)
            }
        }
        for (book in catalog.books) {
            assertEquals(8, book.chapters.size)
            assertEquals(21, catalog.pages(book.id).size)
            assertTrue(book.id.contains("qa"))
            for (chapter in book.chapters) {
                for (page in chapter.pages) {
                    assertTrue(page.id.contains("qa"))
                    val puzzle = BookPageSessionRules.puzzle(catalog, book.id, page.id)
                    assertTrue(puzzleIds.add(puzzle.id))
                    assertTrue(catalog.matchesPublishedPuzzle(book.id, page.id, puzzle))
                    assertEquals(page.boardSize.targets, puzzle.targets.size)
                    assertTrue(puzzle.targets.isNotEmpty())
                }
            }
            assertEquals(0, BookProgressRules.completedCount(
                catalog, com.playereden.gridmates.wordsearch.core.BookLibraryProgress(), book.id
            ))
        }
    }
}
