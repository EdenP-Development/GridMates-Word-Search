package com.playereden.gridmates.wordsearch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.PuzzleBook
import kotlin.math.absoluteValue

/**
 * WS-16Q — ONE full-width swipeable bookshelf, with real neighboring books
 * extending toward the physical viewport edge. No frozen miniature copies,
 * duplicate book visuals or decorative masks. Buttons move the same pager.
 *
 * The cloth edition stays inside the daisy frame. Legacy covers use the
 * additional 18dp gutter so the outer edge of the screen clips the next book.
 *
 * Book size, book IDs, selected progress, tap-to-open, and saved focus are
 * unchanged. Fullscreen and Standard share the same carousel logic.
 */
@Composable
internal fun Ws16BookCoverPager(
    books: List<PuzzleBook>,
    pagerState: PagerState,
    fieldNotesArt: Boolean,
    onCoverTap: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (books.isEmpty()) return

    BoxWithConstraints(modifier.fillMaxWidth().qaTrackBounds("Book carousel").testTag("ws16-shared-cover-carousel")) {
        val contentWidth = maxWidth
        // Matching GridMatesShell's existing 18dp Home page gutter.
        // The pager fills the actual horizontal viewport without stretching
        // the shelf or allowing labels/cards to slip under the phone edges.
        val illustrated = hasClothEdition(books.first().theme)
        val cabinet = if (illustrated) clothImage("ws35/cloth/daisy-case-v1.png") else null
        val edgeBleed = if (cabinet == null) 18.dp else 0.dp
        val viewportWidth = contentWidth + edgeBleed * 2
        val coverWidth = (contentWidth * (if (cabinet == null) .59f else .43f)).coerceIn(136.dp, 186.dp)
            .coerceAtMost((contentWidth - 80.dp).coerceAtLeast(120.dp))
        val sidePadding = ((viewportWidth - coverWidth) / 2).coerceAtLeast(0.dp)
        // Compact Home uses the space above the covers for the remaining actions.
        val carouselHeight = if (compact) 228.dp else 252.dp
        val shelfRise = 6.dp
        val shelfTop = carouselHeight - 42.dp - shelfRise

        Box(Modifier.fillMaxWidth().height(carouselHeight)) {
            val ledge = Modifier.align(Alignment.BottomCenter).offset(y = -shelfRise)
            if (cabinet != null) {
                val frame = RoundedCornerShape(14.dp)
                // Use the crown at its original proportions. The ledge masks the crop.
                Box(Modifier.fillMaxWidth().height(shelfTop + 13.dp).clip(frame)
                    .border(1.dp, Color(0xFF693012), frame)) {
                    Image(cabinet, null, Modifier.matchParentSize(), alignment = Alignment.TopCenter,
                        contentScale = ContentScale.Crop)
                }
                RecessedShelf(Modifier.fillMaxWidth().offset(y = shelfTop - 10.dp).height(52.dp)
                    .qaTrackBounds("Wooden shelf").testTag("ws16e-storybook-shelf"))
            } else if (illustrated) {
                IllustratedLedge(ledge.qaTrackBounds("Wooden shelf").testTag("ws16e-storybook-shelf"))
            } else Ws16EStorybookShelf(ledge)

            // One real Pager draws the center AND the adjacent pages and moves
            // them together. Fixed book-sized pages + symmetrical padding
            // center the focused volume and reveal partial neighbors.
            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(coverWidth),
                contentPadding = PaddingValues(horizontal = sidePadding),
                pageSpacing = 3.dp,
                beyondViewportPageCount = 1,
                key = { page -> books[page].id },
                modifier = Modifier.align(Alignment.TopCenter)
                    .requiredWidth(viewportWidth)
                    .height(shelfTop)
                    .testTag("ws14d-cover-pager")
            ) { page ->
                val book = books[page]
                val focused = pagerState.settledPage == page
                val interactionSource = remember(book.id) { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                Box(
                    modifier = Modifier.fillMaxWidth().height(shelfTop)
                        .graphicsLayer {
                            // As one book moves toward the edge, it subtly
                            // recedes; the incoming book grows as it centers.
                            // Origin at bottom keeps every book resting on the
                            // shelf even while scaled or midway through a swipe.
                            val distance = (
                                (pagerState.currentPage - page) +
                                    pagerState.currentPageOffsetFraction
                            ).absoluteValue.coerceIn(0f, 1f)
                            val scale = (1f - .12f * distance) * (if (pressed) 0.985f else 1f)
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(.5f, 1f)
                        }
                        .semantics {
                            contentDescription =
                                (if (focused) "Play " else "Select ") +
                                    book.title.removeSuffix(" · TEST BOOK")
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button
                        ) {
                            if (!pagerState.isScrollInProgress) {
                                onCoverTap(page, focused)
                            }
                        }
                        .testTag("ws14d-cover-" + book.id),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    BookArt(
                        theme = book.theme,
                        kind = BookArtKind.COVER,
                        modifier = Modifier.width(coverWidth - 8.dp).height(shelfTop)
                            .padding(top = if (cabinet != null) 12.dp else 0.dp),
                        fieldNotes = fieldNotesArt,
                        restingOnShelf = true
                    )
                }
            }

            // The same page selection as a neighbouring cover tap. No extra
            // chrome or focus stops on the single-volume release shelf.
            if (books.size > 1) {
                val arrowSize = with(LocalDensity.current) { 24.dp.toSp() }
                for (step in listOf(-1, 1)) {
                    val next = pagerState.settledPage + step
                    val previous = step < 0
                    val label = if (previous) "Previous book" else "Next book"
                    FilledTonalIconButton(
                        colors = if (cabinet == null) IconButtonDefaults.filledTonalIconButtonColors()
                        else IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF205235), contentColor = Color(0xFFFFEDC6),
                            disabledContainerColor = Color(0xDD693012),
                            disabledContentColor = Color(0xB0FFEDC6)),
                        onClick = {
                            if (!pagerState.isScrollInProgress && next in books.indices) {
                                onCoverTap(next, false)
                            }
                        },
                        enabled = next in books.indices && !pagerState.isScrollInProgress,
                        modifier = Modifier
                            // The bottom rail is 48 dp tall. Keep the tap targets
                            // outside the book art, even with both neighbours visible.
                            .align(when {
                                cabinet != null && previous -> Alignment.BottomStart
                                cabinet != null -> Alignment.BottomEnd
                                previous -> Alignment.CenterStart
                                else -> Alignment.CenterEnd
                            })
                            .padding(horizontal = if (cabinet != null) 8.dp else 0.dp)
                            .offset(y = if (cabinet != null) 0.dp else (-24).dp)
                            .size(48.dp)
                            .then(if (cabinet == null) Modifier else Modifier.border(
                                1.dp, Color(0xFFEABD6B), RoundedCornerShape(50)))
                            .semantics { contentDescription = label }
                            .testTag(if (previous) "ws16-carousel-prev" else "ws16-carousel-next")
                    ) {
                        Text(if (previous) "‹" else "›", fontSize = arrowSize,
                            modifier = Modifier.clearAndSetSemantics { })
                    }
                }
            }
        }
    }
}
