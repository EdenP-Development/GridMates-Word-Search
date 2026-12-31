package com.playereden.gridmates.wordsearch

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipe
import com.playereden.gridmates.wordsearch.core.BookPageSessionRules
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

private val DpRect.height: Dp get() = bottom - top

class Ws72HomeFitAndroidTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val scroll get() = compose.onNodeWithTag("home-mode-scroll")
    private val daily get() = compose.onNodeWithTag("ws16-action-daily")
    private val together get() = compose.onNodeWithTag("ws16-action-together")

    @Test fun originalBooksShareOneHomePager() {
        android.util.Log.i("HomePager", "Activity launched, accelerated=" +
            compose.activity.window.decorView.isHardwareAccelerated)
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasTestTag("ws16-selected-book")).fetchSemanticsNodes().isNotEmpty()
        }
        android.util.Log.i("HomePager", "Book visible")
        val next = compose.onNodeWithTag("ws16-carousel-next")
        val previous = compose.onNodeWithTag("ws16-carousel-prev")
        val title = compose.onNodeWithTag("ws16-selected-book")
        title.assertTextContains("Woodland", substring = true)
        android.util.Log.i("HomePager", "Woodland loaded")
        next.assertIsDisplayed().performClick()
        compose.waitForIdle()
        title.assertTextContains("Space", substring = true)
        next.performClick()
        compose.waitForIdle()
        title.assertTextContains("Garden", substring = true)
        android.util.Log.i("HomePager", "Garden reached")
        repeat(2) {
            previous.performClick()
            compose.waitForIdle()
        }
        title.assertTextContains("Woodland", substring = true)
        android.util.Log.i("HomePager", "Returned to Woodland")
        recordLayout("original-books")
        android.util.Log.i("HomePager", "Captured Home")
        val viewport = scroll.getUnclippedBoundsInRoot()
        for (tag in listOf("home-open-book", "ws16-full-shelf", "ws16d-home-collection",
            "ws16-resume-solo", "ws16-action-daily", "ws16-action-together", "ws39-quick-play")) {
            val bounds = compose.onNodeWithTag(tag).assertHasClickAction().getUnclippedBoundsInRoot()
            assertTrue("$tag outside the initial viewport", bounds.top >= viewport.top &&
                bounds.bottom <= viewport.bottom)
        }
        compose.onNodeWithText("0 of 45 pages complete").assertIsDisplayed()
        val runtime = QaBookshelfRuntime.installed(context)
        val woodland = runtime.shelf.catalog.books.single {
            it.theme == com.playereden.gridmates.wordsearch.core.WordTheme.WOODLAND
        }
        compose.onNodeWithTag("home-open-book").performClick()
        compose.waitForIdle()
        // Only the disposable offline runner opts into advancing the QA save.
        val solve = java.io.File(context.filesDir, "ws12-disposable-emulator").delete()
        val done = if (solve) 1 else 0
        if (solve) {
            val page = runtime.shelf.catalog.pages(woodland.id).first()
            val owner = requireNotNull(runtime.shelf.ownerOf(page.id))
            val board = BookPageSessionRules.puzzle(runtime.catalog, owner, page.id)
            for (word in board.targets) {
                val start = word.positions.first()
                val end = word.positions.last()
                compose.onNodeWithTag("word-grid-touch-area").performTouchInput {
                    val dx = width.toFloat() / board.size
                    val dy = height.toFloat() / board.size
                    swipe(Offset((start.col + .5f) * dx, (start.row + .5f) * dy),
                        Offset((end.col + .5f) * dx, (end.row + .5f) * dy), durationMillis = 400L)
                }
                compose.waitForIdle()
            }
            compose.onNodeWithText("1 of 45 pages completed").assertIsDisplayed()
            capture("result")
            val saved = requireNotNull(QaBookshelfRuntime.installed(context).progressStore)
            assertTrue(page.id in saved.progress.volumes[owner]?.completedPageIds.orEmpty())
        }
        compose.onNodeWithContentDescription("Back to Home").performClick()
        compose.waitForIdle()
        title.assertTextContains("Woodland", substring = true)
        compose.onNodeWithText("$done of 45 pages complete").assertIsDisplayed()
        capture("returned")
        compose.onNodeWithTag("ws16-profile").performClick()
        compose.onNodeWithTag("ws16c-profile-summary").assertIsDisplayed()
        if (solve) {
            compose.onNodeWithTag("ws16bu-profile-completed").assertTextContains("1 puzzle completed")
            compose.onNodeWithTag("ws16bu-profile-words").assertTextContains("12 words found")
        }
        capture("profile")
        compose.onNodeWithTag("ws16c-profile-collection").performScrollTo().performClick()
        compose.onNodeWithTag("ws16bu-edit-profile-name").assertIsDisplayed().performClick()
        compose.onNodeWithText("Cancel").performClick()
        capture("portraits")
        for (tab in listOf("fonts", "achievements", "albums")) {
            compose.onNodeWithTag("ws25-collection-tab-$tab").performClick()
            capture(tab)
        }
        compose.onNodeWithContentDescription("Back to Profile").performClick()
        compose.onNodeWithContentDescription("Back to Home").performClick()
        compose.onNodeWithTag("ws16-full-shelf").performClick()
        compose.onNodeWithTag("ws16bh-spine-" + woodland.id).performClick()
        compose.onNodeWithText("$done of 45 pages completed", substring = true).assertIsDisplayed()
        capture("preview")
        compose.onNodeWithTag("library-view-pages").performClick()
        compose.onNodeWithText("$done of 45 pages completed").assertIsDisplayed()
        capture("journal")
    }

    /** Real compact-phone font scale on the existing offline Home journey emulator.
     * Navigate earned collections without equipping, editing or solving again. */
    @Test fun profileAndAlbumsRemainReachableAt200PercentText() {
        checkDisplay(320, 2f)
        compose.waitForIdle()
        val pagerProblems = mutableListOf<String>()
        val beforeStore = SoloStore(context)
        val beforeProfile = beforeStore.profile
        val beforeFont = beforeStore.selectedBoardFontId
        val runtime = QaBookshelfRuntime.installed(context)
        val beforeBooks = requireNotNull(runtime.progressStore).progress
        val albums = BookQaPilot.bookAlbums(runtime.catalog, runtime.shelf,
            beforeBooks, beforeProfile.bookAwards)
        assertEquals(setOf(com.playereden.gridmates.wordsearch.core.WordTheme.WOODLAND,
            com.playereden.gridmates.wordsearch.core.WordTheme.GARDEN,
            com.playereden.gridmates.wordsearch.core.WordTheme.SPACE),
            albums.values.map { it.theme }.toSet())

        compose.onNodeWithTag("ws16-profile").assertIsDisplayed().performClick()
        val identity = compose.onNodeWithTag("ws28-profile-identity-row")
        val progress = compose.onNodeWithTag("ws28-profile-progress-section")
        val summary = compose.onNodeWithTag("ws16c-profile-summary").getUnclippedBoundsInRoot()
        assertTrue(identity.getUnclippedBoundsInRoot().bottom <=
            progress.getUnclippedBoundsInRoot().top + 1.dp)
        assertTrue(progress.getUnclippedBoundsInRoot().bottom <= summary.bottom + 1.dp)
        compose.onNodeWithTag("ws16bu-profile-completed").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("ws16bu-profile-words").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("ws26-profile-collection-progress").performScrollTo().assertIsDisplayed()
        capture("large-profile")
        for (tag in listOf("ws16c-profile-my-puzzles", "ws16c-profile-records")) {
            compose.onNodeWithTag(tag).performScrollTo().assertHasClickAction().assertIsDisplayed()
        }
        compose.onNodeWithTag("ws16c-profile-collection")
            .performScrollTo().assertIsDisplayed().performClick()

        for (tab in listOf("portraits", "fonts", "achievements", "albums")) {
            val node = compose.onNodeWithTag("ws25-collection-tab-$tab")
            node.assertHasClickAction().assertIsDisplayed()
            assertTrue("$tab target is too short",
                node.getUnclippedBoundsInRoot().height >= 48.dp)
        }
        compose.onNodeWithTag("ws16bu-edit-profile-name").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        compose.onNodeWithTag("portraits-next").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Page 2 of", substring = true).performScrollTo().assertIsDisplayed()
        capture("large-portraits")
        pagerProblems += pagerLabelProblems("portraits")
        compose.onNodeWithTag("ws25-collection-tab-fonts").performClick()
        compose.onNodeWithTag("ws16bv-font-license-atkinson").performScrollTo().assertIsDisplayed()
        capture("large-fonts")
        compose.onNodeWithTag("ws25-collection-tab-achievements").performClick()
        compose.onNodeWithTag("achievements-next").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Page 2 of", substring = true).performScrollTo().assertIsDisplayed()
        capture("large-achievements")
        pagerProblems += pagerLabelProblems("achievements")

        compose.onNodeWithTag("ws25-collection-tab-albums").performClick()
        capture("large-albums")
        for ((id, album) in albums) {
            compose.onNodeWithTag("book-album-link-$id")
                .performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithText("${album.earnedCount} of ${album.stamps.size} stamps earned")
                .performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("book-stamp-${album.stamps.last().goal.id}")
                .performScrollTo().assertIsDisplayed()
            if (album.theme == com.playereden.gridmates.wordsearch.core.WordTheme.WOODLAND)
                capture("large-woodland-album")
            compose.onNodeWithContentDescription("Back to albums").assertIsDisplayed().performClick()
        }
        compose.onNodeWithTag("activity-album-link").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Activity album").performScrollTo().assertIsDisplayed()
        capture("large-activity-album")
        compose.onNodeWithContentDescription("Back to albums").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Back to Profile").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Back to Home").performScrollTo().performClick()

        compose.waitForIdle()
        val after = SoloStore(context)
        assertEquals("Read-only Collection navigation changed profile", beforeProfile, after.profile)
        assertEquals(beforeFont, after.selectedBoardFontId)
        assertEquals(beforeBooks, requireNotNull(QaBookshelfRuntime.installed(context).progressStore).progress)
        assertTrue("Collection pager labels must fit on one line: ${pagerProblems.joinToString("; ")}",
            pagerProblems.isEmpty())
    }

    private fun pagerLabelProblems(id: String): List<String> = buildList {
        // Snapshot the actual arrangement in one scroll position before inspecting labels.
        val counterBounds = compose.onNodeWithText("Page 2 of", substring = true).getUnclippedBoundsInRoot()
        val previousBounds = compose.onNodeWithTag("$id-previous").getUnclippedBoundsInRoot()
        val nextBounds = compose.onNodeWithTag("$id-next").getUnclippedBoundsInRoot()
        val arrangement = "counter=$counterBounds previous=$previousBounds next=$nextBounds"
        android.util.Log.i("WsPagerLayout", "$id $arrangement")
        val rootBounds = compose.onRoot().getUnclippedBoundsInRoot()
        for ((name, bounds) in listOf("counter" to counterBounds, "previous" to previousBounds, "next" to nextBounds)) {
            if (!containsBounds(rootBounds, bounds)) add("$id $name extends beyond the app viewport")
        }
        if (overlappingBounds(previousBounds, nextBounds) ||
            overlappingBounds(counterBounds, previousBounds) || overlappingBounds(counterBounds, nextBounds))
            add("$id pager controls overlap: $arrangement")
        for ((suffix, label) in listOf("previous" to "Previous", "next" to "Next")) {
            val button = compose.onNodeWithTag("$id-$suffix").performScrollTo().assertIsDisplayed()
            val buttonBounds = button.getUnclippedBoundsInRoot()
            if (buttonBounds.height < 48.dp) add("$id $label target under 48dp")
            val results = mutableListOf<TextLayoutResult>()
            val textNode = compose.onNodeWithText(label, useUnmergedTree = true)
            textNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            assertEquals("$id $label rendered layout count", 1, results.size)
            val result = results.single()
            val input = result.layoutInput
            val lineBounds = if (result.lineCount > 0)
                "firstLineLeft=${result.getLineLeft(0)} firstLineRight=${result.getLineRight(0)} " +
                    "lastLineBottom=${result.getLineBottom(result.lineCount - 1)}"
            else "noLines"
            val details = "overflowWidth=${result.didOverflowWidth} overflowHeight=${result.didOverflowHeight} " +
                "constraints=${input.constraints} layoutPx=${result.size} " +
                "paragraphPx=${result.multiParagraph.width}x${result.multiParagraph.height} " +
                "density=${input.density.density} fontScale=${input.density.fontScale} " +
                "fontSize=${input.style.fontSize} lineHeight=${input.style.lineHeight} " +
                "$lineBounds buttonDp=$buttonBounds textDp=${textNode.getUnclippedBoundsInRoot()} $arrangement"
            val visibleProblems = visibleSingleLineProblems(result, label)
            val textBounds = textNode.getUnclippedBoundsInRoot()
            val textContained = containsBounds(buttonBounds, textBounds)
            val comparison = "directProblems=$visibleProblems contained=$textContained"
            android.util.Log.i("WsPagerLayout", "$id $label $details $comparison")
            if (visibleProblems.isNotEmpty() || !textContained)
                add("$id $label direct visibility: $comparison")
            // Characterize the new geometry/visibility check against the R14 wrapping
            // failure mode using the exact real label's font, density and resolver.
            var controlSummary = ""
            if (id == "portraits" && suffix == "next") {
                val (wrapped, ellipsized) = compose.runOnIdle {
                    val measurer = TextMeasurer(input.fontFamilyResolver, input.density, input.layoutDirection)
                    val narrow = Constraints(maxWidth = (result.size.width / 2).coerceAtLeast(1))
                    measurer.measure(input.text, style = input.style, softWrap = true,
                        constraints = narrow) to
                        measurer.measure(input.text, style = input.style, softWrap = true,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, constraints = narrow)
                }
                val wrapProblems = visibleSingleLineProblems(wrapped, label)
                val ellipsisProblems = visibleSingleLineProblems(ellipsized, label)
                val didEllipsize = ellipsized.lineCount == 1 && ellipsized.isLineEllipsized(0)
                val control = "wrappedLines=${wrapped.lineCount} wrapProblems=$wrapProblems " +
                    "ellipsisProblems=$ellipsisProblems ellipsized=$didEllipsize"
                controlSummary = " negativeControl=$control"
                android.util.Log.i("WsPagerLayout", "negative controls $control")
                if (wrapped.lineCount <= 1 || wrapProblems.isEmpty() ||
                    !didEllipsize || ellipsisProblems.isEmpty())
                    add("$id negative control did not reproduce and reject clipping: $control")
            }
            // Keep the original assertion until both real layouts and the deliberately
            // constrained controls establish whether this generic flag is misleading.
            if (result.lineCount != 1 || result.hasVisualOverflow)
                add("$id $label: ${result.lineCount} lines, overflow=${result.hasVisualOverflow}; $details $comparison$controlSummary")
        }
    }

    private fun containsBounds(outer: DpRect, inner: DpRect): Boolean =
        inner.left >= outer.left && inner.top >= outer.top &&
            inner.right <= outer.right && inner.bottom <= outer.bottom

    private fun overlappingBounds(a: DpRect, b: DpRect): Boolean =
        a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom

    private fun visibleSingleLineProblems(result: TextLayoutResult, label: String): List<String> = buildList {
        // Test the fixed ASCII action label itself, not the paragraph container width.
        if (result.layoutInput.text.text != label) add("wrong label")
        if (result.lineCount != 1) {
            add("lines=${result.lineCount}")
            return@buildList
        }
        if (result.getLineStart(0) != 0 || result.getLineEnd(0, visibleEnd = true) != label.length)
            add("visibleRange=${result.getLineStart(0)}..${result.getLineEnd(0, visibleEnd = true)}")
        if (result.isLineEllipsized(0)) {
            add("ellipsized")
            return@buildList
        }
        if (result.didOverflowHeight) add("height overflow")
        // Only tolerate subpixel float rounding, not missing characters or clipped text.
        val tolerancePx = 0.5f
        fun outside(left: Float, top: Float, right: Float, bottom: Float): Boolean =
            left < -tolerancePx || top < -tolerancePx ||
                right > result.size.width + tolerancePx || bottom > result.size.height + tolerancePx
        if (outside(result.getLineLeft(0), result.getLineTop(0), result.getLineRight(0), result.getLineBottom(0)))
            add("line outside layout")
        if (result.layoutInput.text.text == label) {
            for (index in label.indices) {
                val box = result.getBoundingBox(index)
                if (outside(box.left, box.top, box.right, box.bottom)) add("character $index outside layout")
            }
        }
    }

    @Test fun captureV114Home() {
        checkDisplay(360, 1f)
        compose.onNodeWithTag("ws41-home-title").assertIsDisplayed()
        recordLayout("v114-home")
        assertTrue(daily.getUnclippedBoundsInRoot().height >= 67.dp)
    }

    @Test fun tallPortraitHomeFitsWithoutVerticalScrolling() {
        checkDisplay(360, 1f)
        recordLayout("v115-home")
        assertEquals("Home still scrolls on the matching portrait layout", 0f, scrollRange(), 0f)
        val viewport = scroll.getUnclippedBoundsInRoot()
        for (tag in listOf("ws41-home-title", "ws16-full-shelf", "ws16d-home-collection",
            "ws16-resume-solo", "ws16-action-daily", "ws16-action-together", "ws39-quick-play",
            "ws16-new-solo", "ws16-my-puzzles")) {
            val bounds = compose.onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue("$tag extends outside Home", bounds.top >= viewport.top &&
                bounds.bottom <= viewport.bottom)
        }
        val dailyBounds = daily.assertHasClickAction().getUnclippedBoundsInRoot()
        val togetherBounds = together.assertHasClickAction().getUnclippedBoundsInRoot()
        assertTrue(dailyBounds.height in 48.dp..55.dp)
        assertTrue(togetherBounds.height in 48.dp..55.dp)
        assertEquals(dailyBounds.top.value, togetherBounds.top.value, .5f)
        compose.onNodeWithTag("ws14d-cover-pager").performTouchInput {
            swipeLeft(startX = width * .76f, endX = width * .23f)
        }
        compose.onNodeWithText("2 of 3").assertIsDisplayed()
        assertEquals(0f, scrollRange(), 0f)
    }

    @Test fun shortPhoneAtLargeTextKeepsAllActionsReachable() {
        checkDisplay(320, 2f)
        assertTrue("The short, large-text layout needs a scrollable Home", scrollRange() > 0f)
        daily.performScrollTo().assertHasClickAction().assertIsDisplayed()
        together.performScrollTo().assertHasClickAction().assertIsDisplayed()
        val dailyBounds = daily.getUnclippedBoundsInRoot()
        val togetherBounds = together.getUnclippedBoundsInRoot()
        assertTrue(togetherBounds.top >= dailyBounds.bottom)
        assertTrue(dailyBounds.height >= 48.dp && togetherBounds.height >= 48.dp)
        compose.onNodeWithTag("ws16-new-solo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("ws16-my-puzzles").performScrollTo().assertIsDisplayed()
        recordLayout("v115-home-large-text")
    }

    private fun scrollRange() = scroll.fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange].maxValue()

    private fun checkDisplay(widthDp: Int, scale: Float) {
        val config = compose.activity.resources.configuration
        assertTrue("Expected ${widthDp}dp, received ${config.screenWidthDp}dp",
            abs(widthDp - config.screenWidthDp) <= 1)
        assertTrue("Expected font scale $scale, received ${config.fontScale}",
            abs(scale - config.fontScale) < .01f)
    }

    private fun recordLayout(name: String) {
        val bounds = scroll.getUnclippedBoundsInRoot()
        context.openFileOutput("ws72-$name.txt", 0).bufferedWriter().use {
            it.write("verticalScrollMaxPx=${scrollRange()}\n")
            it.write("viewportHeightDp=${bounds.height.value}\n")
            it.write("dailyHeightDp=${daily.getUnclippedBoundsInRoot().height.value}\n")
            it.write("togetherHeightDp=${together.getUnclippedBoundsInRoot().height.value}\n")
        }
        capture(name)
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        // Preserve full-device evidence and a separately labeled app-root capture.
        // The root crop cannot establish that the whole device is unobstructed.
        if (name.startsWith("large-")) {
            val app = compose.onRoot().captureToImage().asAndroidBitmap()
            try {
                context.openFileOutput("ws72-$name-app-root.png", 0).use {
                    check(app.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            } finally {
                app.recycle()
            }
        }
        val automation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
        // Compose semantics can precede the hardware compositor and dialog dismissal.
        automation.waitForIdle(500, 5000)
        android.os.SystemClock.sleep(400)
        val bitmap = checkNotNull(automation.takeScreenshot())
        try {
            context.openFileOutput("ws72-$name.png", 0).use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }
}
