package com.playereden.gridmates.wordsearch

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.BookCatalog
import com.playereden.gridmates.wordsearch.core.BookChapter
import com.playereden.gridmates.wordsearch.core.BookLibraryProgress
import com.playereden.gridmates.wordsearch.core.BookPage
import com.playereden.gridmates.wordsearch.core.PuzzleBoardSize
import com.playereden.gridmates.wordsearch.core.PuzzleBook
import com.playereden.gridmates.wordsearch.core.PuzzleChallenge
import com.playereden.gridmates.wordsearch.core.WordTheme
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** QA source tests: real bookcase browsing, no fabricated shelf inventory. */
class QaActualBookcaseAndroidTest {
    @get:Rule val compose = createComposeRule()

    private fun fixture(theme: WordTheme, tag: String, digest: Char): PuzzleBook {
        val page = BookPage(
            id = tag + "-page-one",
            puzzleId = "wordsearch:v2:en:" + theme.name + ":BOOK_SHORT:CLASSIC:1001",
            generatorVersion = 2,
            lexiconVersion = "fixture-en-v1",
            boardSize = PuzzleBoardSize.BOOK_SHORT,
            challenge = PuzzleChallenge.CLASSIC,
            seed = 1001L,
            boardSha256 = digest.toString().repeat(64)
        )
        return PuzzleBook(
            id = tag + "-volume-one",
            title = tag.replaceFirstChar { it.uppercase() } + " · TEST BOOK",
            volume = 1,
            theme = theme,
            chapters = listOf(BookChapter(tag + "-chapter-one", "Getting Started", listOf(page)))
        )
    }

    private val woodland = fixture(WordTheme.WOODLAND, "woodland", 'a')
    private val space = fixture(WordTheme.SPACE, "space", 'b')
    private val garden = fixture(WordTheme.GARDEN, "garden", 'c')
    private val catalog = BookCatalog(listOf(woodland, space, garden))

    @Test fun packedCaseShowsAllThreeBooksAndSceneryAtLargeText() {
        var selected: String? = null
        compose.setContent {
            GridMatesTheme {
                val systemDensity = LocalDensity.current.density
                CompositionLocalProvider(LocalDensity provides Density(systemDensity, 2f)) {
                    Box(Modifier.width(320.dp).height(720.dp)) {
                        PuzzleBookshelfScreen(
                            catalog, BookLibraryProgress(),
                            onBack = {}, onOpenBook = { selected = it },
                            showPrototypeArt = true, fieldNotesArt = true
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("illustrated-cabinet").assertIsDisplayed()
        for (theme in listOf("woodland", "space", "garden")) {
            compose.onNodeWithTag("bound-spine-$theme", useUnmergedTree = true).assertIsDisplayed()
        }
        val title = compose.onNodeWithText("Your Library").assertIsDisplayed()
        val textLayouts = mutableListOf<TextLayoutResult>()
        title.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(textLayouts) }
        assertTrue(textLayouts.any { layout ->
            val lastLine = layout.lineCount - 1
            !layout.isLineEllipsized(lastLine) &&
                layout.getLineEnd(lastLine, visibleEnd = true) == "Your Library".length
        })
        val titleBottom = title.fetchSemanticsNode().boundsInRoot.bottom
        for (book in catalog.books) {
            val spine = compose.onNode(
                hasTestTag("ws16bh-spine-" + book.id) and
                    hasAnyAncestor(hasTestTag("ws16at-movable-shelf-0"))
            ).assertIsDisplayed()
            assertTrue(spine.fetchSemanticsNode().boundsInRoot.top > titleBottom)
        }
        compose.onNodeWithTag("ws16at-movable-shelf-1").assertIsDisplayed()
        captureLibrary("bookcase-large-type.png")
        compose.onNodeWithTag("ws35-binding-blank-1-2", useUnmergedTree = true)
            .assertIsDisplayed().assertHasNoClickAction()
        compose.onNodeWithTag("ws16bk-bookcase-pager").assertDoesNotExist()
        compose.onNodeWithTag("ws16bh-spine-" + garden.id).performClick()
        compose.onNodeWithText("Garden").assertIsDisplayed()
        compose.onNodeWithTag("library-view-pages").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(garden.id, selected) }
    }

    @Test fun sparseCatalogUsesDecorativeBindingsAndKeepsBookLocations() {
        var visibleCatalog by mutableStateOf(BookCatalog(listOf(woodland)))
        var openedBookId: String? = null
        compose.setContent {
            GridMatesTheme {
                PuzzleBookshelfScreen(
                    catalog = visibleCatalog,
                    progress = BookLibraryProgress(),
                    onBack = {},
                    onOpenBook = { openedBookId = it },
                    showPrototypeArt = true,
                    fieldNotesArt = true
                )
            }
        }

        val woodlandSpine = compose.onNodeWithTag("ws16bh-spine-" + woodland.id).assertIsDisplayed()
        val woodlandCenter = woodlandSpine.fetchSemanticsNode().boundsInRoot.center.x
        val gardenSlot = compose.onNodeWithTag("ws35-binding-blank-0-1", useUnmergedTree = true)
            .assertIsDisplayed().assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        val gardenCenter = gardenSlot.fetchSemanticsNode().boundsInRoot.center.x
        compose.onNodeWithTag("ws35-binding-blank-1-0", useUnmergedTree = true).assertIsDisplayed().assertHasNoClickAction()
        compose.onNodeWithTag("ws16bk-bookcase-pager").assertDoesNotExist()
        captureLibrary("bookcase-one-volume.png")
        // A physical center tap hits the middle binding. Exercise the
        // accessible group action independently of the three touch targets.
        compose.onNodeWithTag("future-bindings-0")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithText("Coming Soon").assertIsDisplayed()
        compose.onNodeWithTag("library-view-pages").assertDoesNotExist()
        captureLibrary("bookcase-blank.png")
        compose.onNodeWithTag("blank-cover-auburn").assertIsDisplayed()
        compose.onNodeWithText("Return to Library").performClick()
        // The lower shelf is empty even on a three-slot phone.
        listOf("auburn", "slate", "tobacco").forEachIndexed { index, finish ->
            compose.onNodeWithTag("ws35-binding-blank-1-$index", useUnmergedTree = true)
                .performTouchInput { click() }
            compose.onNodeWithTag("blank-cover-$finish").assertIsDisplayed()
            compose.onNodeWithText("Return to Library").performClick()
        }
        compose.onNodeWithTag("future-volume").assertDoesNotExist()
        compose.runOnIdle { assertTrue(openedBookId == null) }

        compose.runOnIdle { visibleCatalog = BookCatalog(listOf(woodland, garden)) }
        gardenSlot.assertDoesNotExist()
        val gardenSpine = compose.onNodeWithTag("ws16bh-spine-" + garden.id).assertIsDisplayed()
        assertEquals(gardenCenter, gardenSpine.fetchSemanticsNode().boundsInRoot.center.x, 1f)
        assertEquals(woodlandCenter, woodlandSpine.fetchSemanticsNode().boundsInRoot.center.x, 1f)
        compose.onNodeWithTag("ws35-binding-blank-0-2", useUnmergedTree = true).assertIsDisplayed().assertHasNoClickAction()
        captureLibrary("bookcase-two-volumes.png")

        compose.runOnIdle { visibleCatalog = catalog }
        captureLibrary("bookcase-three-volumes.png")
        compose.onNodeWithTag("ws16bh-spine-" + garden.id).performClick()
        compose.onNodeWithText("Garden").assertIsDisplayed()
        compose.onNodeWithTag("library-view-pages").performClick()
        compose.runOnIdle { assertEquals(garden.id, openedBookId) }

        val originals = BookQaPilot.catalog()
        val realGarden = originals.books.single { it.theme == WordTheme.GARDEN }
        compose.runOnIdle { visibleCatalog = originals }
        compose.onNodeWithTag("ws16bh-spine-" + realGarden.id).performClick()
        compose.onNodeWithTag("library-pulled-cover-" + realGarden.id).assertIsDisplayed()
        captureLibrary("bookcase-garden.png")
        compose.onNodeWithText("Back to shelf").performClick()
        compose.onNodeWithTag("ws16bh-spine-" + realGarden.id).assertIsDisplayed()
        val realSpace = originals.books.single { it.theme == WordTheme.SPACE }
        compose.onNodeWithTag("ws16bh-spine-" + realSpace.id).performClick()
        compose.onNodeWithTag("library-pulled-cover-" + realSpace.id).assertIsDisplayed()
        captureLibrary("bookcase-space.png")
        compose.onNodeWithText("Back to shelf").performClick()
        compose.onNodeWithTag("ws16bh-spine-" + realSpace.id).assertIsDisplayed()
        compose.runOnIdle { assertEquals(garden.id, openedBookId) }
    }

    @Test fun shortCabinetPacksSpines() {
        var selected: String? = null
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(320.dp).height(600.dp)) {
                    WS16ATModularLibraryScene(books = catalog.books, onBack = {},
                        onBookSelected = { selected = it }, onPreviousArt = null, packedCatalog = true)
                }
            }
        }
        val left = compose.onNodeWithTag("ws16bh-spine-" + space.id).assertIsDisplayed()
        val right = compose.onNodeWithTag("ws16bh-spine-" + garden.id).assertIsDisplayed()
        val a = left.fetchSemanticsNode().boundsInRoot
        val b = right.fetchSemanticsNode().boundsInRoot
        assertTrue(kotlin.math.abs(a.right - b.left) < 2f && a.bottom == b.bottom)
        val frame = compose.onNodeWithTag("illustrated-cabinet").fetchSemanticsNode().boundsInRoot
        val bay = compose.onNodeWithTag("ws16at-movable-shelf-0").fetchSemanticsNode().boundsInRoot
        val row = compose.onNodeWithTag("ws35-binding-shelf-0").fetchSemanticsNode().boundsInRoot
        assertEquals(frame.width * .8f, bay.width, 2f)
        assertTrue(row.width >= bay.width * .95f && row.width <= bay.width)
        compose.onNodeWithTag("ws35-binding-blank-0-3", useUnmergedTree = true).assertIsDisplayed()
        captureLibrary("bookcase-short.png")
        right.performClick()
        compose.runOnIdle { assertEquals(garden.id, selected) }
    }

    @Test fun originalEditionEvidence() {
        val original = BookQaPilot.catalog()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val seen = mutableSetOf<String>()
        context.openFileOutput("original-books.tsv", 0).bufferedWriter().use { out ->
            out.write("book\tchapter\tpage\tsize\tchallenge\tseed\tversion\tdigest\tpuzzle\trows\tpaths\n")
            for (book in original.books) {
                assertEquals(21, original.pages(book.id).size)
                for (chapter in book.chapters) for (page in chapter.pages) {
                    val puzzle = com.playereden.gridmates.wordsearch.core.BookPageSessionRules
                        .puzzle(original, book.id, page.id)
                    assertTrue(original.matchesPublishedPuzzle(book.id, page.id, puzzle))
                    assertTrue(seen.add(puzzle.id))
                    val paths = puzzle.targets.joinToString(";") { target ->
                        target.word + ":" + target.positions.joinToString(",") {
                            (it.row * puzzle.size + it.col).toString()
                        }
                    }
                    out.write(listOf(book.id, chapter.title, page.id, puzzle.size, page.challenge,
                        page.seed, page.generatorVersion, page.boardSha256, puzzle.id,
                        puzzle.rows.joinToString("/"), paths).joinToString("\t") + "\n")
                }
            }
        }
        assertEquals(63, seen.size)
    }

    @Test fun woodlandJournalKeepsChapterAndSessionAcrossBack() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val original = BookQaPilot.catalog()
        val book = original.books.single { it.theme == WordTheme.WOODLAND }
        val second = book.chapters[1]
        val page = second.pages.first()
        val ordinal = original.pages(book.id).indexOf(page) + 1
        val sessionName = "journal-test-${System.nanoTime()}.dat"
        val progressName = "progress-test-${System.nanoTime()}.dat"
        try {
            val sessions = BookPageSessionStore(ctx, original, sessionName)
            val progress = BookLibraryStore(ctx, original, progressName)
            compose.setContent {
                GridMatesTheme {
                    BookLibraryFlow(original, progress, sessions, "classic",
                        onExit = {}, showPrototypeArt = true,
                        safeContentPadding = WindowInsets.safeDrawing.asPaddingValues())
                }
            }
            val spine = compose.onNodeWithTag("ws16bh-spine-" + book.id)
            spine.assertIsDisplayed().performClick()
            compose.onNodeWithTag("library-pulled-cover-" + book.id).assertIsDisplayed()
            captureLibrary("bookcase-woodland.png")
            compose.onNodeWithTag("library-view-pages").performClick()
            compose.onNodeWithTag("journal-window").assertIsDisplayed()
            compose.onNodeWithTag("journal-prev").assertIsNotEnabled()
            captureLibrary("bookcase-journal.png")
            compose.onNodeWithTag("book-chapters").performClick()
            compose.onNodeWithTag("book-chapter-picker").assertIsDisplayed()
            captureLibrary("bookcase-contents.png")
            compose.onNodeWithTag("book-chapter-jump-" + second.id).performClick()
            compose.onNodeWithTag("journal-prev").assertIsEnabled().performClick()
            compose.onNodeWithTag("journal-prev").assertIsNotEnabled()
            compose.onNodeWithTag("journal-next").performClick()
            compose.onNodeWithTag("journal-prev").assertIsEnabled()
            compose.onNodeWithContentDescription("Bookmark page $ordinal").performClick()
            compose.runOnIdle { assertEquals(page.id, progress.progress.volumes[book.id]?.bookmarkedPageId) }
            compose.onNodeWithContentDescription("Play page $ordinal").performClick()
            compose.onNodeWithTag("ws14k-back-to-book").performClick()
            compose.onNodeWithContentDescription("Resume page $ordinal").assertIsDisplayed()
            captureLibrary("bookcase-bookmark.png")
            compose.onNodeWithContentDescription("Resume page $ordinal").performClick()
            compose.onNodeWithTag("ws14k-back-to-book").performClick()
            compose.onNodeWithTag("journal-prev").assertIsEnabled()
            compose.runOnIdle {
                assertTrue(BookPageSessionStore(ctx, original, sessionName).session(book.id, page.id) != null)
                assertEquals(1, sessions.journal.sessions.size)
            }
            // Exercise recovery of a solved session through the normal book route.
            val puzzle = com.playereden.gridmates.wordsearch.core.BookPageSessionRules
                .puzzle(original, book.id, page.id)
            compose.runOnIdle {
                for (target in puzzle.targets) {
                    val result = sessions.claim(book.id, page.id, target.positions.first(), target.positions.last())
                    assertEquals(com.playereden.gridmates.wordsearch.core.ClaimStatus.FOUND, result.status)
                }
            }
            compose.onNodeWithContentDescription("Resume page $ordinal").performClick()
            compose.onNodeWithTag("journal-result-seal").assertIsDisplayed()
            captureLibrary("bookcase-complete.png")
            compose.onNodeWithTag("ws14k-back-to-book").performClick()
            compose.onNodeWithTag("journal-complete-$ordinal").assertIsDisplayed()
            compose.onNodeWithContentDescription("Review page $ordinal").assertIsDisplayed()
            compose.runOnIdle {
                val reopened = BookLibraryStore(ctx, original, progressName)
                assertEquals(setOf(page.id), reopened.progress.volumes[book.id]?.completedPageIds)
            }
            compose.onNodeWithTag("ws15-back").performClick()
            spine.assertIsDisplayed()
            for (other in original.books.filter { it.theme != WordTheme.WOODLAND }) {
                compose.onNodeWithTag("ws16bh-spine-" + other.id).performClick()
                compose.onNodeWithTag("library-view-pages").performClick()
                compose.onNodeWithTag("journal-window").assertIsDisplayed()
                captureLibrary("bookcase-journal-" + other.theme.name.lowercase() + ".png")
                compose.onNodeWithTag("ws15-back").performClick()
            }
        } finally {
            for (name in listOf(sessionName, progressName)) {
                for (suffix in listOf("", ".bak", ".new")) java.io.File(ctx.filesDir, name + suffix).delete()
            }
        }
    }

    private fun captureLibrary(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.waitForIdle()
        // Capture the composited display, including modal windows, without forcing a redraw.
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.waitForIdle(150, 5000)
        val bitmap = checkNotNull(automation.takeScreenshot())
        try {
            context.openFileOutput(name, 0).use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun newBooksReplacePlaceholdersInShelfOrder() {
        var books by mutableStateOf(catalog.books)
        val fourth = fixture(WordTheme.WOODLAND, "fourth", 'd')
        val fifth = fixture(WordTheme.SPACE, "fifth", 'e')
        val sixth = fixture(WordTheme.GARDEN, "sixth", 'f')
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(393.dp).height(730.dp)) {
                    WS16ATModularLibraryScene(
                        books = books, onBack = {}, onBookSelected = {}, onPreviousArt = {},
                        packedCatalog = true
                    )
                }
            }
        }
        fun spine(book: PuzzleBook, shelf: Int) = compose.onNode(
            hasTestTag("ws16bh-spine-" + book.id) and
                hasAnyAncestor(hasTestTag("ws16at-movable-shelf-$shelf"))
        )
        val originalCenters = catalog.books.map { spine(it, 0).fetchSemanticsNode().boundsInRoot.center.x }
        val fourthSlot = compose.onNodeWithTag("ws35-binding-blank-0-3", useUnmergedTree = true)
            .assertIsDisplayed().assertHasNoClickAction()
        val fifthSlot = compose.onNodeWithTag("ws35-binding-blank-0-4", useUnmergedTree = true)
            .assertIsDisplayed().assertHasNoClickAction()
        val sixthSlot = compose.onNodeWithTag("ws35-binding-blank-1-0", useUnmergedTree = true)
            .assertIsDisplayed().assertHasNoClickAction()
        val fourthCenter = fourthSlot.fetchSemanticsNode().boundsInRoot.center.x
        val sixthCenter = sixthSlot.fetchSemanticsNode().boundsInRoot.center.x
        val fifthCenter = fifthSlot.fetchSemanticsNode().boundsInRoot.center.x

        compose.runOnIdle { books = books + fourth }
        fourthSlot.assertDoesNotExist()
        fifthSlot.assertIsDisplayed()
        assertEquals(fourthCenter, spine(fourth, 0).fetchSemanticsNode().boundsInRoot.center.x, 1f)

        compose.runOnIdle { books = books + fifth }
        fifthSlot.assertDoesNotExist()
        assertEquals(fifthCenter, spine(fifth, 0).fetchSemanticsNode().boundsInRoot.center.x, 1f)
        compose.runOnIdle { books = books + sixth }
        sixthSlot.assertDoesNotExist()
        assertEquals(sixthCenter, spine(sixth, 1).fetchSemanticsNode().boundsInRoot.center.x, 1f)
        assertEquals(originalCenters,
            catalog.books.map { spine(it, 0).fetchSemanticsNode().boundsInRoot.center.x })
    }

    @Test fun packedCaseSwipesToMorePlayableBooks() {
        val many = List(11) { i -> woodland.copy(id = "test-volume-$i", volume = i + 1) }
        var selected: String? = null
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(360.dp).height(750.dp)) {
                    WS16ATModularLibraryScene(
                        books = many,
                        onBack = {},
                        onBookSelected = { selected = it },
                        onPreviousArt = {},
                        packedCatalog = true
                    )
                }
            }
        }
        compose.onNodeWithTag("ws16at-prev").assertIsNotEnabled()
        captureLibrary("bookcase-full.png")
        compose.onNodeWithTag("ws16at-bookcase-pages").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("ws16at-page-1").assertIsDisplayed()
        captureLibrary("bookcase-overflow.png")
        compose.onNodeWithTag("ws16at-next").assertIsNotEnabled()
        compose.onNodeWithTag("ws16bh-spine-" + many.last().id)
            .assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(many.last().id, selected) }
    }

    @Test fun bookcaseShowsSpinesAndPullOutPreviewUsesStableBookId() {
        var selected: String? = null
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(360.dp).height(730.dp)) {
                    PuzzleBookshelfScreen(
                        catalog = catalog, progress = BookLibraryProgress(),
                        onBack = {}, onOpenBook = { selected = it },
                        showPrototypeArt = true, fieldNotesArt = true,
                        onToggleArt = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("real-bookcase-screen").assertExists()
        compose.onNodeWithTag("wooden-shelf-plank-0").assertExists()
        compose.onNodeWithTag("ws16ai-painted-bookcase").assertExists()
        compose.onNodeWithTag("library-spine-" + woodland.id).assertExists()
        compose.onNodeWithTag("library-spine-" + space.id).assertExists()
        compose.onNodeWithTag("library-spine-" + garden.id).assertExists()
        compose.onNodeWithTag("book-cover-" + woodland.id).assertDoesNotExist()
        compose.onNodeWithTag("library-spine-" + woodland.id).performClick()
        compose.onNodeWithTag("library-pulled-book-dialog").assertExists()
        compose.onNodeWithTag("library-pulled-cover-" + woodland.id).assertExists()
        compose.onNodeWithText("Woodland").assertExists()
        compose.onNodeWithTag("library-view-pages").performClick()
        compose.runOnIdle { assertEquals(woodland.id, selected) }
        compose.onNodeWithText("Browse your puzzle books").assertExists()

        // Second tier shares a painted cabinet and decorative anonymous bindings.
        compose.onNodeWithTag("bookcase-shelf-1").assertExists()
        compose.onNodeWithTag("wooden-shelf-plank-1").assertExists()
        compose.onNodeWithText("Locked").assertDoesNotExist()
    }

    @Test fun largeFontShowsRealSpinesWithoutChangingCatalog() {
        compose.setContent {
            GridMatesTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    Box(Modifier.width(320.dp).height(700.dp)) {
                        PuzzleBookshelfScreen(
                            catalog, BookLibraryProgress(),
                            onBack = {}, onOpenBook = {},
                            showPrototypeArt = true, fieldNotesArt = false
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("real-bookcase-screen").assertExists()
        compose.onNodeWithTag("library-spine-" + woodland.id).assertExists()
        compose.onNodeWithTag("library-spine-" + garden.id).assertExists()
        compose.onNodeWithTag("library-spine-" + garden.id).performClick()
        compose.onNodeWithTag("library-view-pages").assertExists()
    }

    @Test fun oneBookDoesNotInventMoreVolumesOrLockedPlaceholders() {
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(360.dp).height(700.dp)) {
                    PuzzleBookshelfScreen(
                        BookCatalog(listOf(woodland)), BookLibraryProgress(),
                        onBack = {}, onOpenBook = {},
                        showPrototypeArt = true, fieldNotesArt = true
                    )
                }
            }
        }
        compose.onNodeWithText("1 book in your library").assertExists()
        compose.onNodeWithTag("library-spine-" + woodland.id).assertExists()
        compose.onNodeWithTag("library-spine-" + space.id).assertDoesNotExist()
        compose.onNodeWithTag("library-spine-" + garden.id).assertDoesNotExist()
        compose.onNodeWithText("Locked").assertDoesNotExist()
    }

    @Test fun modularPortraitPacksThreeRealSpinesSideBySide() {
        var selected: String? = null
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(360.dp).height(760.dp)) {
                    WS16ATModularLibraryScene(
                        books = catalog.books,
                        onBack = {},
                        onBookSelected = { selected = it },
                        onPreviousArt = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("ws16at-modular-library").assertExists()
        compose.onNodeWithTag("ws16at-movable-shelf-0").assertExists()
        compose.onNodeWithTag("ws16at-movable-shelf-1").assertExists()
        compose.onNodeWithTag("ws16at-movable-shelf-2").assertDoesNotExist()
        compose.onNodeWithTag("ws16bh-packed-shelf-0").assertExists()
        compose.onNodeWithTag("ws16bh-packed-shelf-1").assertExists()
        compose.onNodeWithTag("ws16bh-spine-" + woodland.id).assertExists()
        compose.onNodeWithTag("ws16bh-spine-" + space.id).assertExists()
        compose.onNodeWithTag("ws16bh-spine-" + garden.id).assertExists()
        compose.onNodeWithTag("ws16bi-blank-cell-0-0").assertExists()
        compose.onNodeWithTag("ws16bi-blank-cell-1-0").assertExists()
        compose.onNodeWithTag("ws16bi-mounted-shelf").assertExists()
        compose.onNodeWithTag("ws16bi-real-shadow-" + woodland.id).assertExists()
        compose.onNodeWithTag("ws16bg-cover-" + woodland.id).assertDoesNotExist()
        compose.onNodeWithTag("ws16bb-upcoming-label").assertDoesNotExist()
        compose.onNodeWithTag("ws16bc-visible-future-0-3").assertDoesNotExist()
        compose.onNodeWithText("3 books").assertDoesNotExist()
        compose.onNodeWithTag("ws16bk-bookcase-pager").assertExists()
        compose.onNodeWithTag("ws16bk-pager-rail").assertDoesNotExist()
        compose.onNodeWithTag("ws16bk-page-dots").assertExists()
        compose.onNodeWithTag("ws16at-prev").assertExists().assertIsNotEnabled()
        compose.onNodeWithTag("ws16at-next").assertExists()

        val woodlandBounds = compose.onNodeWithTag("ws16bh-spine-" + woodland.id)
            .fetchSemanticsNode().boundsInRoot
        val spaceBounds = compose.onNodeWithTag("ws16bh-spine-" + space.id)
            .fetchSemanticsNode().boundsInRoot
        val gardenBounds = compose.onNodeWithTag("ws16bh-spine-" + garden.id)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("All owned volumes must be on the same first shelf",
            kotlin.math.abs(woodlandBounds.top - gardenBounds.top) < 2f)
        assertTrue("Spines pack side-by-side, not spaced hero items",
            kotlin.math.abs(woodlandBounds.right - spaceBounds.left) < 4f)

        val titleBounds = compose.onNodeWithTag("ws16at-library-title")
            .fetchSemanticsNode().boundsInRoot
        val topArt = compose.onNodeWithTag("ws16bh-art-" + woodland.id)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Carved title must leave a visible gap above the real spines",
            topArt.top >= titleBounds.bottom + 10f)
        val backBounds = compose.onNodeWithTag("ws16at-back")
            .fetchSemanticsNode().boundsInRoot
        val menuBounds = compose.onNodeWithTag("ws16at-previous-art")
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Title must not crowd the Back touch target",
            titleBounds.left >= backBounds.right - 1f)
        assertTrue("Title must not crowd the artwork/options touch target",
            titleBounds.right <= menuBounds.left + 1f)
        val lowerShelf = compose.onNodeWithTag("ws16at-movable-shelf-1")
            .fetchSemanticsNode().boundsInRoot
        val pagerBounds = compose.onNodeWithTag("ws16bk-bookcase-pager")
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Bookcase pager must sit below the second wooden shelf",
            pagerBounds.top > lowerShelf.bottom)
        compose.onNodeWithTag("ws16at-real-count").assertDoesNotExist()

        compose.onNodeWithTag("ws16bh-spine-" + garden.id).performClick()
        compose.runOnIdle { assertEquals(garden.id, selected) }
    }

    @Test fun tallPortraitExpandsToThreeRealShelvesWithLargeCatalog() {
        val many = (0 until 10).map { i ->
            fixture(
                when (i % 3) {
                    0 -> WordTheme.WOODLAND
                    1 -> WordTheme.SPACE
                    else -> WordTheme.GARDEN
                },
                "volume-$i",
                'a'
            )
        }
        var selected: String? = null
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(360.dp).height(980.dp)) {
                    WS16ATModularLibraryScene(
                        books = many,
                        onBack = {},
                        onBookSelected = { selected = it },
                        onPreviousArt = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("ws16bh-packed-shelf-0").assertExists()
        compose.onNodeWithTag("ws16bh-packed-shelf-1").assertExists()
        compose.onNodeWithTag("ws16bh-packed-shelf-2").assertExists()
        compose.onNodeWithTag("ws16bh-spine-" + many.first().id).assertExists()
        compose.onNodeWithTag("ws16bh-spine-" + many.last().id).assertExists()
        compose.onNodeWithText("10 books").assertDoesNotExist()
        compose.onNodeWithTag("ws16bk-bookcase-pager").assertExists()
        compose.onNodeWithTag("ws16bb-upcoming-label").assertDoesNotExist()

        val lastBinding = compose.onNodeWithTag("ws16bh-spine-" + many.last().id)
            .fetchSemanticsNode().boundsInRoot
        val firstBinding = compose.onNodeWithTag("ws16bh-spine-" + many.first().id)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Overflow goes onto lower real shelf",
            lastBinding.top > firstBinding.bottom)

        compose.onNodeWithTag("ws16bh-spine-" + many.last().id).performClick()
        compose.runOnIdle { assertEquals(many.last().id, selected) }
    }

    @Test fun portraitSafeInsetsLeaveTitleClearAndNavigationBelowShelves() {
        compose.setContent {
            GridMatesTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    Box(Modifier.width(360.dp).height(760.dp)) {
                        WS16ATModularLibraryScene(
                            books = catalog.books,
                            onBack = {}, onBookSelected = {},
                            onPreviousArt = {},
                            // Simulate real phone status/navigation overlap:
                            // Library controls live inside the safe overlay.
                            safeContentPadding = PaddingValues(top = 42.dp)
                        )
                    }
                }
            }
        }
        val title = compose.onNodeWithTag("ws16at-library-title")
            .fetchSemanticsNode().boundsInRoot
        val upper = compose.onNodeWithTag("ws16bh-art-" + woodland.id)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Book tops must clear the title on inset Android screens",
            upper.top >= title.bottom + 12f)
        val lowerShelf = compose.onNodeWithTag("ws16at-movable-shelf-1")
            .fetchSemanticsNode().boundsInRoot
        val pager = compose.onNodeWithTag("ws16bk-bookcase-pager")
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Moving the rail down must not intersect the lower shelf",
            pager.top > lowerShelf.bottom)
        compose.onNodeWithTag("ws16at-prev").assertIsNotEnabled()
        compose.onNodeWithTag("ws16at-next").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("ws16bk-future-bookcase-1").assertExists()
    }

    @Test fun portraitBrowsesFutureWordlessBookcasesWithoutFakeOwnership() {
        var selected: String? = null
        compose.setContent {
            GridMatesTheme {
                Box(Modifier.width(360.dp).height(760.dp)) {
                    WS16ATModularLibraryScene(
                        books = catalog.books,
                        onBack = {},
                        onBookSelected = { selected = it },
                        onPreviousArt = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("ws16bk-bookcase-pager").assertExists()
        compose.onNodeWithTag("ws16bk-dot-0").assertExists()
        compose.onNodeWithTag("ws16bk-dot-1").assertExists()
        compose.onNodeWithTag("ws16bk-dot-2").assertExists()
        compose.onNodeWithTag("ws16at-real-count").assertDoesNotExist()
        compose.onNodeWithTag("ws16at-next").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("ws16bk-future-bookcase-1").assertExists()
        compose.onNodeWithTag("ws16bi-blank-cell-2-0").assertExists()
        compose.onNodeWithTag("ws16bi-blank-cell-3-0").assertExists()
        compose.onNodeWithTag("ws16bh-spine-" + woodland.id).assertDoesNotExist()
        compose.onNodeWithTag("ws16at-next").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("ws16bk-future-bookcase-2").assertExists()
        compose.onNodeWithTag("ws16bi-blank-cell-4-0").assertExists()
        compose.onNodeWithTag("ws16at-prev").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("ws16bk-future-bookcase-1").assertExists()
        compose.onNodeWithTag("ws16at-prev").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("ws16bh-spine-" + woodland.id).assertExists()
        compose.onNodeWithTag("ws16bh-spine-" + garden.id).performClick()
        compose.runOnIdle { assertEquals(garden.id, selected) }
    }

    @Test fun returnFromRealVolumeRestoresPreviousCabinetPage() {
        // A growing catalog creates real volumes on page two, not just
        // decorative future cases. Simulate opening the 9th book and Back.
        val many = (0 until 9).map { i ->
            fixture(WordTheme.WOODLAND, "volume-$i", 'a')
        }
        var chosen: String? = null
        var observedPage = -1
        compose.setContent {
            var shelfPage by remember { mutableIntStateOf(0) }
            var inBook by remember { mutableStateOf(false) }
            GridMatesTheme {
                Box(Modifier.width(360.dp).height(760.dp)) {
                    if (inBook) {
                        TextButton(onClick = { inBook = false }) {
                            Text("Back to Library")
                        }
                    } else {
                        WS16ATModularLibraryScene(
                            books = many,
                            onBack = {},
                            onBookSelected = { id ->
                                chosen = id
                                inBook = true
                            },
                            onPreviousArt = {},
                            initialPage = shelfPage,
                            onPageChanged = { page ->
                                shelfPage = page
                                observedPage = page
                            }
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("ws16at-next").performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, observedPage) }
        compose.onNodeWithTag("ws16bh-spine-" + many.last().id).performClick()
        compose.runOnIdle { assertEquals(many.last().id, chosen) }
        compose.onNodeWithText("Back to Library").performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, observedPage) }
        compose.onNodeWithTag("ws16at-prev").assertIsEnabled()
        compose.onNodeWithTag("ws16bh-spine-" + many.last().id).assertExists()
    }
}
