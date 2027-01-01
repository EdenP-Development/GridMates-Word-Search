package com.playereden.gridmates.wordsearch

import com.playereden.gridmates.wordsearch.core.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Qualify the original three books against real debug recipes without enabling
 * QA-only packs, previews or unreviewed albums in the public source set. */
class OriginalEditionReviewTest {
    private val original = BookQaPilot.catalog()
    private val woodland = WoodlandBetaCatalog.BOOK_ID
    private val mapping = WoodlandBetaCatalog.pageMapping.toMutableMap()

    private fun edition(theme: WordTheme): PuzzleBook {
        val name = theme.name.lowercase()
        val old = requireNotNull(original.book("$name-qa-volume-one"))
        val id = "$name-volume-one"
        val lines = requireNotNull(javaClass.getResource("/reviewed-books/$name.tsv"))
            .readText().lines().drop(1).filter(String::isNotBlank)
        assertEquals(21, lines.size)
        var index = 0
        val chapters = old.chapters.mapIndexed { chapterIndex, chapter ->
            val pages = chapter.pages.map { page ->
                val fields = lines[index++].split('\t')
                val puzzle = BookPageSessionRules.puzzle(original, old.id, page.id)
                val proposed = "$name-" + chapter.title.lowercase().replace(' ', '-') +
                    "-" + (chapter.pages.indexOf(page) + 1)
                val expected = listOf(page.id, chapter.title, proposed,
                    "${puzzle.size}×${puzzle.size}", page.challenge.name, page.seed.toString(),
                    page.generatorVersion.toString(), BookBoardDigest.sha256(puzzle),
                    puzzle.targets.joinToString(", ") { it.word })
                assertEquals(page.id, expected, fields)
                mapping[BookPageAddress(old.id, page.id)] = BookPageAddress(id, fields[2])
                page.copy(id = fields[2])
            }
            BookChapter("$name-edition-chapter-${chapterIndex + 1}", chapter.title, pages)
        }
        return old.copy(id = id, chapters = chapters)
    }

    private val candidate = BookCatalog(WoodlandBetaCatalog.catalog.books +
        listOf(edition(WordTheme.SPACE), edition(WordTheme.GARDEN)))
    private val additions = mapping.filterValues { it.bookId != woodland }

    private fun partial(catalog: BookCatalog, bookId: String, page: BookPage): BookPageSession {
        val puzzle = BookPageSessionRules.puzzle(catalog, bookId, page.id)
        return BookPageSession(bookId, page.id, page.puzzleId, page.boardSha256,
            setOf(puzzle.targets.first().id), mapOf(puzzle.targets.last().id to 1), 93L)
    }

    @Test fun allOriginalAlbumsHaveFourReachableStampsWithoutExtendedGoals() {
        val empty = BookQaPilot.bookAlbums(original,
            BookShelfPresentation(original, BookQaPilot.editorialBookIds), null, emptyList())
        assertEquals(original.books.map { it.id }.toSet(), empty.keys)
        for (book in candidate.books) {
            val id = book.id
            val initial = requireNotNull(BookAlbumRules.originalEdition(candidate, id, null, emptyList()))
            assertEquals(listOf(1, 2, 3, 21), initial.stamps.map { it.goal.target })
            assertEquals(0, initial.earnedCount)
            val old = empty.getValue(original.books.single { it.theme == book.theme }.id)
            assertEquals(old.stamps.map { it.goal.id }, initial.stamps.map { it.goal.id })
            val pages = candidate.pages(id)
            for ((count, earned) in listOf(1 to 1, 2 to 2, 11 to 2, 12 to 3, 20 to 3, 21 to 4)) {
                val done = pages.take(count).map { it.id }.toSet()
                val progress = BookLibraryProgress(mapOf(id to BookVolumeProgress(id, done)))
                val award = pages.first().let {
                    BookPageAward(id, it.id, it.puzzleId, it.boardSha256, it.boardSize.targets)
                }
                val album = requireNotNull(BookAlbumRules.originalEdition(candidate, id,
                    progress, listOf(award)))
                assertEquals(earned, album.earnedCount)
                assertEquals(count, album.stamps.last().completed)
            }
        }
    }

    @Test fun threeBookUpgradeAndAlreadyMigratedWoodlandAgreeWithoutReplay() {
        WoodlandBetaCatalog.catalog.requireCompatibleUpgrade(candidate)
        assertEquals(63, mapping.size)
        assertEquals(42, additions.size)
        val direct = BookJournalTransfer(original, candidate, mapping)
        val expand = BookJournalTransfer(original, candidate, additions)
        val source = original.books.associate { book ->
            val pages = original.pages(book.id)
            book.id to BookVolumeProgress(book.id, setOf(pages.first().id), pages[1].id)
        }
        val progress = BookLibraryProgress(source)
        val sessions = BookPageSessionJournal(original.books.flatMap { book ->
            original.pages(book.id).drop(1).map { partial(original, book.id, it) }
        })
        val raw = BookProgressCodec.encode(original, progress)
        val open = BookPageSessionCodec.encode(original, sessions)
        var profile = SoloProfile(SoloProgressRules.fresh(seed = 787L))
        for (book in original.books) {
            profile = BookRewardRules.award(profile, original, progress, book.id,
                original.pages(book.id).first().id)
        }
        val first = direct.transfer(profile, raw, open)
        val intermediate = BookJournalTransfer.reviewedWoodland().transfer(profile, raw, open)
        val staged = expand.addDormantVolumes(intermediate, raw, open)
        assertEquals(first.profile, staged.profile)
        assertEquals(3, staged.profile.bookAwards.size)
        val restored = BookProgressCodec.decode(candidate, staged.progress)
        assertEquals(BookProgressCodec.decode(candidate, first.progress), restored)
        val resumed = BookPageSessionCodec.decode(candidate, staged.sessions)
        assertEquals(60, resumed.sessions.size)
        assertEquals(BookPageSessionCodec.decode(candidate, first.sessions).sessions.toSet(),
            resumed.sessions.toSet())
        for (old in sessions.sessions) {
            val to = mapping.getValue(BookPageAddress(old.bookId, old.pageId))
            check(old.copy(bookId = to.bookId, pageId = to.pageId) in resumed.sessions)
        }
        for (book in candidate.books) {
            val pages = candidate.pages(book.id)
            assertEquals(BookVolumeProgress(book.id, setOf(pages.first().id), pages[1].id),
                restored.volumes[book.id])
            assertEquals(staged.profile, BookRewardRules.award(staged.profile, candidate,
                restored, book.id, pages.first().id))
        }
        // Existing Woodland has moved on since the first migration.
        val currentPage = candidate.pages(woodland)[6]
        val currentProgress = BookProgressRules.bookmark(candidate,
            BookProgressCodec.decode(candidate, intermediate.progress), woodland, currentPage.id)
        val currentSession = partial(candidate, woodland, currentPage).copy(elapsedSeconds = 397L)
        val current = intermediate.copy(
            progress = BookProgressCodec.encode(candidate, currentProgress),
            sessions = BookPageSessionCodec.encode(candidate, BookPageSessionJournal(listOf(currentSession))))
        val expanded = expand.addDormantVolumes(current, raw, open)
        assertEquals(currentProgress.volumes[woodland],
            BookProgressCodec.decode(candidate, expanded.progress).volumes[woodland])
        assertEquals(listOf(currentSession), BookPageSessionCodec.decode(candidate, expanded.sessions)
            .sessions.filter { it.bookId == woodland })
        assertThrows(IllegalArgumentException::class.java) {
            expand.addDormantVolumes(expanded, raw, open)
        }
        assertThrows(IllegalArgumentException::class.java) {
            expand.addDormantVolumes(current, raw, open.copyOf(open.size - 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            expand.addDormantVolumes(current.copy(progress = current.progress.copyOf(10)), raw, open)
        }
        assertThrows(IllegalArgumentException::class.java) {
            expand.addDormantVolumes(current.copy(profile = expanded.profile), raw, open)
        }
        assertEquals(progress, BookProgressCodec.decode(original, raw))
        assertEquals(sessions.sessions.toSet(), BookPageSessionCodec.decode(original, open).sessions.toSet())
    }
}
