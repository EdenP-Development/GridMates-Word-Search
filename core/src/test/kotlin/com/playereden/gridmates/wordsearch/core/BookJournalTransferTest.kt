package com.playereden.gridmates.wordsearch.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BookJournalTransferTest {
    private val oldBook = "woodland-qa-volume-one"
    private val newBook = "woodland-volume-one"
    private val oldFirst = "woodland-qa-page-one"
    private val oldSecond = "woodland-qa-page-two"
    private val oldThird = "woodland-qa-page-three"
    private val newFirst = "woodland-getting-started-1"
    private val newSecond = "woodland-getting-started-2"

    private fun catalog(id: String, pages: List<BookPage>) = BookCatalog(listOf(
        PuzzleBook(id, "Woodland", 1, WordTheme.WOODLAND, listOf(
            BookChapter("$id-chapter-one", "Getting Started", pages)
        ))
    ))

    private fun fixedPage(
        id: String, seed: Long, size: PuzzleBoardSize, challenge: PuzzleChallenge, digest: String
    ) = BookPage(
        id, WordSearchGeneratorV2.puzzleId(WordTheme.WOODLAND, size, challenge, seed),
        WordSearchGeneratorV2.CONTENT_VERSION, "woodland-opening-v1", size, challenge, seed, digest
    )

    private val first = fixedPage(oldFirst, 171, PuzzleBoardSize.BOOK_SHORT, PuzzleChallenge.RELAXED,
        "c69379c39ac14728774daf13d24d59448f096a86ad7a32b9d8695348bdb416e7")
    private val second = fixedPage(oldSecond, 172, PuzzleBoardSize.BOOK_CLASSIC, PuzzleChallenge.CLASSIC,
        "3b466946f356cd54384b1b4b61799fac2a130f6f95cb87812d14f10cb5096117")
    private val third = WordSearchGeneratorV2.generate(
        WordTheme.WOODLAND, PuzzleBoardSize.BOOK_BIG, PuzzleChallenge.CLASSIC, 173L
    ).let { fixedPage(oldThird, it.seed, PuzzleBoardSize.BOOK_BIG, PuzzleChallenge.CLASSIC,
        BookBoardDigest.sha256(it)) }
    private val before = catalog(oldBook, listOf(first, second, third))
    private val after = catalog(newBook, listOf(first.copy(id = newFirst), second.copy(id = newSecond)))
    private val pageIds = mapOf(
        BookPageAddress(oldBook, oldFirst) to BookPageAddress(newBook, newFirst),
        BookPageAddress(oldBook, oldSecond) to BookPageAddress(newBook, newSecond)
    )

    private val completed = BookLibraryProgress(mapOf(
        oldBook to BookVolumeProgress(oldBook, setOf(oldFirst, oldThird), oldSecond)
    ))
    private val unfinished = BookPageSession(
        oldBook, oldSecond, second.puzzleId, second.boardSha256,
        foundIds = setOf("THICKET"), hints = mapOf("SAPLING" to 1), elapsedSeconds = 31
    )
    private val progress = BookProgressCodec.encode(before, completed)
    private val sessions = BookPageSessionCodec.encode(before, BookPageSessionJournal(listOf(unfinished)))
    private val award = BookPageAward(oldBook, oldFirst, first.puzzleId, first.boardSha256, 12)
    private val profile = BookRewardRules.award(
        SoloProfile(SoloProgressRules.fresh(seed = 1L)), before, completed, oldBook, oldFirst
    )

    @Test fun movesCompletionBookmarkAndUnfinishedPageWithBothBoardsPinned() {
        val migrator = BookJournalTransfer(before, after, pageIds)
        val result = migrator.transfer(profile, progress, sessions)
        val published = BookProgressCodec.decode(after, result.progress)
        assertEquals(BookVolumeProgress(newBook, setOf(newFirst), newSecond), published.volumes[newBook])
        assertEquals(newSecond, BookProgressRules.continuePage(after, published, newBook)?.id)
        assertEquals(listOf(unfinished.copy(bookId = newBook, pageId = newSecond)),
            BookPageSessionCodec.decode(after, result.sessions).sessions)
        assertEquals(listOf("MUSHROOM", "FOREST", "BEAVER", "BADGER", "MOUSE", "RIVER", "ACORN",
            "HARE", "LEAF", "PINE", "TREE", "FOX"),
            BookPageSessionRules.puzzle(after, newBook, newFirst).targets.map { it.word })
        assertEquals(listOf("THICKET", "RACCOON", "SAPLING", "RABBIT", "SPRUCE", "OTTER", "TRAIL",
            "POND", "NEST", "FERN", "HARE", "LEAF", "MOSS", "PINE", "FOX", "OAK"),
            BookPageSessionRules.puzzle(after, newBook, newSecond).targets.map { it.word })
        assertEquals(completed, BookProgressCodec.decode(before, progress))
        assertEquals(listOf(unfinished), BookPageSessionCodec.decode(before, sessions).sessions)
        val carriedAward = award.copy(bookId = newBook, pageId = newFirst)
        assertEquals(listOf(carriedAward), result.profile.bookAwards)
        assertEquals(result.profile, BookRewardRules.award(result.profile, after, published, newBook, newFirst))
        val repeated = migrator.transfer(result.profile, progress, sessions)
        assertArrayEquals(result.progress, repeated.progress)
        assertArrayEquals(result.sessions, repeated.sessions)
    }

    @Test fun refusesDifferentBoardsAndDuplicateDestinations() {
        val swapped = BookPageAddress(oldBook, oldFirst) to BookPageAddress(newBook, newSecond)
        assertThrows(IllegalArgumentException::class.java) {
            BookJournalTransfer(before, after, mapOf(swapped))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BookJournalTransfer(before, after, pageIds + swapped)
        }
    }

    @Test fun refusesDamageToEitherSourceJournal() {
        val migrator = BookJournalTransfer(before, after, pageIds)
        assertThrows(IllegalArgumentException::class.java) {
            migrator.transfer(profile, progress.copyOf(progress.size - 1), sessions)
        }
        assertThrows(IllegalArgumentException::class.java) {
            migrator.transfer(profile, progress, sessions.copyOf(sessions.size - 1))
        }
    }

    @Test fun checksAwardIdentityAndPreservesAnAwardForAnUnmappedPage() {
        val migrator = BookJournalTransfer(before, after, pageIds)
        val other = BookPageAward(oldBook, oldThird, third.puzzleId, third.boardSha256, 24)
        val withAwards = profile.copy(bookAwards = listOf(award, other))
        assertEquals(listOf(award.copy(bookId = newBook, pageId = newFirst), other),
            migrator.transfer(withAwards, progress, sessions).profile.bookAwards)
        val wrong = profile.copy(bookAwards = listOf(award.copy(wordCount = 11)))
        assertThrows(IllegalArgumentException::class.java) {
            migrator.transfer(wrong, progress, sessions)
        }
    }
}
