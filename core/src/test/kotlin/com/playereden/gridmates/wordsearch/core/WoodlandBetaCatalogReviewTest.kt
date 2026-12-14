package com.playereden.gridmates.wordsearch.core

import java.io.File
import org.junit.Test

class WoodlandBetaCatalogReviewTest {
    private val legacyBookId = "woodland-qa-volume-one"
    private val publicBookId = "woodland-volume-one"
    private val theme = WordTheme.WOODLAND

    private data class ReviewPage(val chapter: String, val publicId: String, val legacyPage: BookPage)

    private fun reviewedPages(): List<ReviewPage> {
        val pack = ReviewedWordPackCodec.decode(
            requireNotNull(javaClass.getResource("/reviewed-packs/en-woodland-v1.tsv")).readText()
        )
        val rows = File(requireNotNull(System.getProperty("woodlandReviewFile"))).readLines().drop(1)
        check(rows.size == 21)
        return rows.map { line ->
            val fields = line.split('\t')
            val (legacyId, chapter, publicId, dimensions, challengeName) = fields
            val seed = fields[5].toLong()
            val generator = fields[6].toInt()
            val digest = fields[7]
            val board = PuzzleBoardSize.bookPresets.single { "${it.cells}×${it.cells}" == dimensions }
            val challenge = PuzzleChallenge.valueOf(challengeName)
            val frozen = when (generator) {
                WordSearchGeneratorV2.CONTENT_VERSION -> null
                WordSearchGeneratorV5.CONTENT_VERSION -> FrozenWordSearchCodec.decode(
                    FrozenWordSearchCodec.encode(WordSearchGeneratorV5.generate(pack, board, challenge, seed, theme))
                )
                else -> error("Unsupported Woodland generator on $legacyId")
            }
            val puzzle = frozen?.puzzle ?: WordSearchGeneratorV2.generate(theme, board, challenge, seed)
            check(BookBoardDigest.sha256(puzzle) == digest) { "Board changed for $legacyId" }
            val answers = puzzle.targets.map { it.word }
            check(answers == fields[8].split(", ")) { "Answers changed for $legacyId" }
            check(answers.all { V4PreviewPlacement.occurrences(puzzle.rows, it) == 1 }) {
                "Ambiguous target in $legacyId"
            }
            val page = BookPage(legacyId, puzzle.id, generator, frozen?.packId ?: "qa-fixture-v2",
                board, challenge, seed, digest, frozen)
            ReviewPage(chapter, publicId, page)
        }
    }

    @Test fun everyProposedPageKeepsItsExactBoardAndSavedProgress() {
        val reviewed = reviewedPages()
        val oldPages = reviewed.map(ReviewPage::legacyPage)
        val oldCatalog = BookCatalog(listOf(PuzzleBook(legacyBookId, "Woodland", 1, theme,
            listOf(BookChapter("woodland-original", "Woodland", oldPages)))))
        val chapters = reviewed.groupBy(ReviewPage::chapter).entries.mapIndexed { index, (title, pages) ->
            BookChapter("woodland-edition-chapter-${index + 1}", title,
                pages.map { it.legacyPage.copy(id = it.publicId) })
        }
        check(chapters.size == 8)
        val newCatalog = WoodlandBetaCatalog.catalog
        check(newCatalog.book(publicBookId)?.chapters == chapters)
        val mapping = WoodlandBetaCatalog.pageMapping
        check(mapping == reviewed.associate {
            BookPageAddress(legacyBookId, it.legacyPage.id) to BookPageAddress(publicBookId, it.publicId)
        })
        val transfer = BookJournalTransfer(oldCatalog, newCatalog, mapping)
        val baseProfile = SoloProfile(SoloProgressRules.fresh(seed = 1L))

        reviewed.forEachIndexed { index, active ->
            val page = active.legacyPage
            val completed = reviewed[(index + 1) % reviewed.size]
            val completedId = completed.legacyPage.id
            val oldProgress = BookLibraryProgress(mapOf(
                legacyBookId to BookVolumeProgress(legacyBookId, setOf(completedId), page.id)
            ))
            val profile = BookRewardRules.award(baseProfile, oldCatalog, oldProgress, legacyBookId, completedId)
            val puzzle = BookPageSessionRules.puzzle(oldCatalog, legacyBookId, page.id)
            val unfinished = BookPageSession(legacyBookId, page.id, page.puzzleId, page.boardSha256,
                setOf(puzzle.targets[0].id), mapOf(puzzle.targets[1].id to 1), elapsedSeconds = 27)
            val oldSessions = BookPageSessionJournal(listOf(unfinished))
            val progressBytes = BookProgressCodec.encode(oldCatalog, oldProgress)
            val sessionBytes = BookPageSessionCodec.encode(oldCatalog, oldSessions)

            val result = transfer.transfer(profile, progressBytes, sessionBytes)
            val pinned = BookJournalTransfer.reviewedWoodland().transfer(profile, progressBytes, sessionBytes)
            check(pinned.profile == result.profile)
            check(pinned.progress.contentEquals(result.progress))
            check(pinned.sessions.contentEquals(result.sessions))
            val newProgress = BookProgressCodec.decode(newCatalog, result.progress)
            check(newProgress.volumes[publicBookId] ==
                BookVolumeProgress(publicBookId, setOf(completed.publicId), active.publicId))
            check(BookPageSessionCodec.decode(newCatalog, result.sessions).sessions.single() ==
                unfinished.copy(bookId = publicBookId, pageId = active.publicId))
            check(result.profile.bookAwards.single() ==
                profile.bookAwards.single().copy(bookId = publicBookId, pageId = completed.publicId))
            check(BookRewardRules.award(result.profile, newCatalog, newProgress, publicBookId,
                completed.publicId) == result.profile)
            check(BookProgressCodec.decode(oldCatalog, progressBytes) == oldProgress)
            check(BookPageSessionCodec.decode(oldCatalog, sessionBytes) == oldSessions)
        }
    }
}
