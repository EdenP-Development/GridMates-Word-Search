package com.playereden.gridmates.wordsearch

import androidx.test.platform.app.InstrumentationRegistry
import com.playereden.gridmates.wordsearch.core.BookCatalog
import com.playereden.gridmates.wordsearch.core.BookChapter
import com.playereden.gridmates.wordsearch.core.BookJournalTransfer
import com.playereden.gridmates.wordsearch.core.BookPageAddress
import com.playereden.gridmates.wordsearch.core.BookPageSessionRules
import com.playereden.gridmates.wordsearch.core.BookProgressRules
import com.playereden.gridmates.wordsearch.core.ClaimStatus
import com.playereden.gridmates.wordsearch.core.PuzzleBook
import com.playereden.gridmates.wordsearch.core.WordTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.playereden.gridmates.wordsearch.core.WoodlandBetaCatalog

class WoodlandOpeningRestoreAndroidTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private inner class Saves(val name: String, val catalog: BookCatalog) {
        val solo = SoloStore(context, "${name}_solo.json")
        val progress = BookLibraryStore(context, catalog, "${name}_books.dat")
        val sessions = BookPageSessionStore(context, catalog, "${name}_sessions.dat")

        fun backups(transfer: BookJournalTransfer? = null) = GameBackupManager(
            context, solo, books = { BookBackupStores(catalog, progress, sessions) },
            journalName = "${name}_restore.json", bookJournalTransfer = transfer
        )
    }

    @Test fun editionMigrationDoesNotReplayAfterNewProgress() {
        val legacy = QaBookshelfRuntime.installed(context).catalog
        val candidate = WoodlandBetaCatalog.catalog
        val prefix = "woodland_once_${System.nanoTime()}"
        try {
            val from = Saves("${prefix}_old", legacy)
            val to = Saves("${prefix}_new", candidate)
            val oldBook = "woodland-qa-volume-one"
            val oldFirst = "woodland-qa-page-one"
            val newBook = "woodland-volume-one"
            val newFirst = "woodland-getting-started-1"
            val newSecond = "woodland-getting-started-2"
            val puzzle = BookPageSessionRules.puzzle(legacy, oldBook, oldFirst)
            assertTrue(from.progress.recordCompletion(oldBook, oldFirst, puzzle,
                puzzle.targets.map { it.id }.toSet()))
            // Completed pages cannot be bookmarked; use a distinct unfinished legacy page.
            assertTrue(from.progress.bookmark(oldBook, "woodland-qa-page-two"))
            val rawProgress = requireNotNull(from.progress.exportForManualBackup())
            val rawSessions = requireNotNull(from.sessions.exportForManualBackup())
            fun manager(saves: Saves) = GameBackupManager(context, saves.solo,
                books = { BookBackupStores(candidate, saves.progress, saves.sessions) },
                journalName = "${prefix}_migration.json",
                bookJournalTransfer = BookJournalTransfer.reviewedWoodland(), editionMigration = true)
            assertTrue(manager(to).migrateEdition({ rawProgress to rawSessions }, { false }))
            assertEquals(setOf(newFirst), to.progress.progress.volumes[newBook]?.completedPageIds)
            assertEquals(newSecond, to.progress.progress.volumes[newBook]?.bookmarkedPageId)
            val newThird = "woodland-a-bigger-challenge-1"
            assertTrue(to.progress.bookmark(newBook, newThird))
            val reopened = Saves(to.name, candidate)
            assertTrue(manager(reopened).migrateEdition(
                { error("Committed migration must not read legacy again") }, { true }))
            assertEquals(newThird, reopened.progress.progress.volumes[newBook]?.bookmarkedPageId)
            assertTrue(rawProgress.contentEquals(requireNotNull(from.progress.exportForManualBackup())))
            assertTrue(rawSessions.contentEquals(requireNotNull(from.sessions.exportForManualBackup())))
        } finally {
            context.filesDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
        }
    }

    @Test fun corruptLegacyJournalBlocksUpgradeWithoutChangingDestination() {
        val legacy = QaBookshelfRuntime.installed(context).catalog
        val candidate = WoodlandBetaCatalog.catalog
        val prefix = "woodland_corrupt_${System.nanoTime()}"
        try {
            val from = Saves("${prefix}_old", legacy)
            val to = Saves("${prefix}_new", candidate)
            val good = requireNotNull(from.progress.exportForManualBackup())
            val sessions = requireNotNull(from.sessions.exportForManualBackup())
            val corrupt = good.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }
            val original = to.backups().exportBackup()
            val manager = GameBackupManager(context, to.solo,
                books = { BookBackupStores(candidate, to.progress, to.sessions) },
                journalName = "${prefix}_migration.json",
                bookJournalTransfer = BookJournalTransfer.reviewedWoodland(), editionMigration = true)
            assertFalse(manager.migrateEdition({ corrupt to sessions }, { false }))
            assertTrue(manager.needsRecovery)
            assertEquals(original, to.backups().exportBackup())
            assertTrue(manager.migrateEdition({ good to sessions }, { false }))
            assertFalse(manager.needsRecovery)
        } finally {
            context.filesDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
        }
    }

    @Test fun pendingMigrationJournalResumesOnRestart() {
        val legacy = QaBookshelfRuntime.installed(context).catalog
        val candidate = WoodlandBetaCatalog.catalog
        val prefix = "woodland_pending_${System.nanoTime()}"
        try {
            val from = Saves("${prefix}_old", legacy)
            val to = Saves("${prefix}_new", candidate)
            val oldBook = "woodland-qa-volume-one"
            val oldPage = "woodland-qa-page-one"
            val newBook = "woodland-volume-one"
            val newPage = "woodland-getting-started-1"
            assertTrue(from.progress.bookmark(oldBook, oldPage))
            val raw = from.backups().exportBackup()
            val receipt = java.io.File(context.filesDir, "${prefix}_migration.json")
            // Simulate process death after the durable write-ahead record, before applying it.
            receipt.writeText(raw)
            val manager = GameBackupManager(context, to.solo,
                books = { BookBackupStores(candidate, to.progress, to.sessions) },
                journalName = receipt.name,
                bookJournalTransfer = BookJournalTransfer.reviewedWoodland(), editionMigration = true)
            assertFalse(manager.needsRecovery)
            assertEquals(newPage, to.progress.progress.volumes[newBook]?.bookmarkedPageId)
            assertEquals(GameBackupManager.COMMITTED, receipt.readText())
            assertEquals(raw, from.backups().exportBackup())
        } finally {
            context.filesDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
        }
    }

    @Test fun mixedLegacyJournalPreservesUnpublishedRecordsAndAwards() {
        val legacy = QaBookshelfRuntime.installed(context).catalog
        val candidate = WoodlandBetaCatalog.catalog
        val prefix = "woodland_mixed_${System.nanoTime()}"
        try {
            val from = Saves("${prefix}_old", legacy)
            val to = Saves("${prefix}_new", candidate)
            val oldBook = "woodland-qa-volume-one"
            val garden = "garden-qa-volume-one"
            val newBook = "woodland-volume-one"
            for ((book, page) in listOf(oldBook to "woodland-qa-page-one", garden to "garden-qa-page-one")) {
                val puzzle = BookPageSessionRules.puzzle(legacy, book, page)
                assertTrue(from.progress.recordCompletion(book, page, puzzle, puzzle.targets.map { it.id }.toSet()))
            }
            assertTrue(from.progress.bookmark(oldBook, "woodland-qa-page-two"))
            assertTrue(from.progress.bookmark(garden, "garden-qa-page-two"))
            assertTrue(from.sessions.open(oldBook, "woodland-qa-page-two"))
            assertTrue(from.sessions.open(garden, "garden-qa-page-two"))
            assertTrue(from.solo.syncBookRewards(legacy, from.progress.progress))
            val original = from.backups().exportBackup()
            val manager = to.backups(BookJournalTransfer.reviewedWoodland())
            assertTrue(manager.restoreBackup(original))
            assertEquals(setOf(newBook), to.progress.progress.volumes.keys)
            assertEquals(setOf("woodland-getting-started-1"), to.progress.progress.volumes[newBook]?.completedPageIds)
            assertEquals("woodland-getting-started-2", to.progress.progress.volumes[newBook]?.bookmarkedPageId)
            assertEquals(setOf("woodland-getting-started-2"), to.sessions.startedPageIds(newBook))
            assertTrue(to.sessions.startedPageIds(garden).isEmpty())
            assertEquals(setOf(newBook, garden), to.solo.profile.bookAwards.map { it.bookId }.toSet())
            assertTrue(to.solo.syncBookRewards(candidate, to.progress.progress))
            assertEquals(2, to.solo.profile.bookAwards.size)
            assertEquals(original, Saves(from.name, legacy).backups().exportBackup())
        } finally {
            context.filesDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
        }
    }

    @Test fun openingChapterRestoresWithItsNewIdsAndTheSameAward() {
        val legacy = QaBookshelfRuntime.installed(context).catalog
        val oldBook = "woodland-qa-volume-one"
        val oldFirst = requireNotNull(legacy.page(oldBook, "woodland-qa-page-one"))
        val oldSecond = requireNotNull(legacy.page(oldBook, "woodland-qa-page-two"))
        assertEquals("c69379c39ac14728774daf13d24d59448f096a86ad7a32b9d8695348bdb416e7", oldFirst.boardSha256)
        assertEquals("3b466946f356cd54384b1b4b61799fac2a130f6f95cb87812d14f10cb5096117", oldSecond.boardSha256)
        val newBook = "woodland-volume-one"
        val newFirst = "woodland-getting-started-1"
        val newSecond = "woodland-getting-started-2"
        val candidate = BookCatalog(listOf(PuzzleBook(newBook, "Woodland", 1, WordTheme.WOODLAND,
            listOf(BookChapter("woodland-getting-started", "Getting Started", listOf(
                oldFirst.copy(id = newFirst, lexiconVersion = "woodland-opening-v1"),
                oldSecond.copy(id = newSecond, lexiconVersion = "woodland-opening-v1")
            )))
        )))
        val transfer = BookJournalTransfer(legacy, candidate, mapOf(
            BookPageAddress(oldBook, oldFirst.id) to BookPageAddress(newBook, newFirst),
            BookPageAddress(oldBook, oldSecond.id) to BookPageAddress(newBook, newSecond)
        ))

        val prefix = "woodland_restore_${System.nanoTime()}"
        try {
            val from = Saves("${prefix}_old", legacy)
            val to = Saves("${prefix}_new", candidate)
            from.solo.updateDisplayName("Woodland Test Reader")
            val complete = BookPageSessionRules.puzzle(legacy, oldBook, oldFirst.id)
            assertTrue(from.progress.recordCompletion(oldBook, oldFirst.id, complete,
                complete.targets.map { it.id }.toSet()))
            assertTrue(from.progress.bookmark(oldBook, oldSecond.id))
            assertTrue(from.solo.syncBookRewards(legacy, from.progress.progress))
            assertEquals(1, from.solo.profile.bookCompletions)
            assertTrue(from.sessions.open(oldBook, oldSecond.id))
            val word = BookPageSessionRules.puzzle(legacy, oldBook, oldSecond.id).targets.first()
            assertEquals(ClaimStatus.FOUND, from.sessions.claim(oldBook, oldSecond.id,
                word.positions.first(), word.positions.last()).status)
            requireNotNull(from.sessions.hint(oldBook, oldSecond.id))
            assertTrue(from.sessions.tick(oldBook, oldSecond.id, 23))
            val originalPage = requireNotNull(from.sessions.session(oldBook, oldSecond.id))
            val raw = from.backups().exportBackup()

            val manager = to.backups(transfer)
            val preview = manager.previewBackup(raw)
            assertEquals(1, preview.completedPages)
            assertEquals(1, preview.savedPages)
            assertTrue(manager.restoreBackup(raw))
            assertFalse(manager.needsRecovery)

            val reopened = Saves(to.name, candidate)
            assertEquals(setOf(newFirst), reopened.progress.progress.volumes[newBook]?.completedPageIds)
            assertEquals(newSecond, BookProgressRules.continuePage(candidate, reopened.progress.progress,
                newBook, reopened.sessions.startedPageIds(newBook))?.id)
            assertEquals(originalPage.copy(bookId = newBook, pageId = newSecond),
                reopened.sessions.session(newBook, newSecond))
            assertTrue(reopened.solo.syncBookRewards(candidate, reopened.progress.progress))
            assertEquals(listOf(from.solo.profile.bookAwards.single().copy(bookId = newBook, pageId = newFirst)),
                reopened.solo.profile.bookAwards)
            assertEquals(from.solo.profile.active, reopened.solo.profile.active)
            assertEquals(from.solo.profile.identity, reopened.solo.profile.identity)
            assertEquals(raw, Saves(from.name, legacy).backups().exportBackup())
        } finally {
            context.filesDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
        }
    }
}
