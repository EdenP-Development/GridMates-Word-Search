package com.playereden.gridmates.wordsearch

import android.content.pm.ApplicationInfo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.BookCatalog
import com.playereden.gridmates.wordsearch.core.BookLibraryProgress
import com.playereden.gridmates.wordsearch.core.BookProgressRules
import com.playereden.gridmates.wordsearch.core.PuzzleBook

/**
 * WS-16H1: A real, expandable spine-out bookcase instead of another cover gallery.
 * No synthetic books or fake locked volume placeholders. Additional rows appear
 * only as the real catalog grows; one additional empty shelf is physical scenery.
 * Selection previews the existing cover and then routes through real book details.
 */
@Composable
internal fun BookcaseBookshelfScreen(
    catalog: BookCatalog,
    progress: BookLibraryProgress,
    onBack: () -> Unit,
    onOpenBook: (String) -> Unit,
    fieldNotesArt: Boolean,
    onToggleArt: (() -> Unit)?,
    onToggleLayout: (() -> Unit)? = null,
    initialCabinetPage: Int = 0,
    onCabinetPageChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    safeContentPadding: PaddingValues = PaddingValues(0.dp)
) {
    BoxWithConstraints(modifier.fillMaxSize().testTag("real-bookcase-screen")) {
        val fontScale = LocalDensity.current.fontScale
        val slotWidth = if (fontScale >= 1.65f) 54.dp else 48.dp
        val slotsPerShelf = ((maxWidth - 46.dp).value / slotWidth.value)
            .toInt().coerceIn(1, 16)
        val capacity = slotsPerShelf * 2
        val pageCount = maxOf(1, (catalog.books.size + capacity - 1) / capacity)
        val pager = rememberPagerState(pageCount = { pageCount })
        val scope = rememberCoroutineScope()
        var selectedBookId by rememberSaveable { mutableStateOf<String?>(null) }
        var previewToolsOpen by remember { mutableStateOf(false) }
        var packedCatalog by rememberSaveable { mutableStateOf(true) }
        // QA-only empty-background inspection; regular books are one tap away.
        var emptyCabinetPreview by rememberSaveable { mutableStateOf(false) }
        // Keep the working WS16AI bookcase as a manually selectable QA rollback.
        var immersiveBooksPreview by rememberSaveable { mutableStateOf(true) }
        val context = LocalContext.current
        val showPreviewTools = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        // Only the verified five-piece QA art can enable this experiment.
        // When available, show it first for immediate phone review; the old
        // illustrated case remains one tap away from the top QA escape.
        val modularAssetsAvailable = remember(context) {
            hasWs16atCabinetArt(context)
        }
        var modularPreview by rememberSaveable(modularAssetsAvailable) {
            mutableStateOf(modularAssetsAvailable)
        }

        if (fieldNotesArt && modularPreview && modularAssetsAvailable) {
            key(packedCatalog) {
                WS16ATModularLibraryScene(
                    books = catalog.books,
                    onBack = onBack,
                    onBookSelected = { selectedBookId = it },
                    onPreviousArt = if (showPreviewTools) {
                        {
                            if (packedCatalog) previewToolsOpen = true
                            else modularPreview = false
                        }
                    } else null,
                    initialPage = initialCabinetPage,
                    onPageChanged = onCabinetPageChanged,
                    safeContentPadding = safeContentPadding,
                    modifier = Modifier.fillMaxSize(),
                    packedCatalog = packedCatalog
                )
            }
        } else if (fieldNotesArt && immersiveBooksPreview) {
            WS16AMInteractiveBookcaseScene(
                books = catalog.books,
                onBack = onBack,
                onBookSelected = { selectedBookId = it },
                onInspectEmpty = {
                    immersiveBooksPreview = false
                    emptyCabinetPreview = true
                },
                onOldCase = {
                    immersiveBooksPreview = false
                    emptyCabinetPreview = false
                },
                onModularCase = if (modularAssetsAvailable) {
                    { modularPreview = true }
                } else null,
                modifier = Modifier.fillMaxSize().padding(safeContentPadding),
                showPreviewTools = showPreviewTools
            )
        } else if (fieldNotesArt && emptyCabinetPreview) {
            WS16ALImmersiveEmptyLibraryScene(
                bookCount = catalog.books.size,
                onBack = onBack,
                onShowBooks = {
                    immersiveBooksPreview = true
                    emptyCabinetPreview = false
                },
                onPreviewOptions = if (showPreviewTools &&
                    (onToggleLayout != null || onToggleArt != null)) {
                    { previewToolsOpen = true }
                } else null,
                modifier = Modifier.fillMaxSize().padding(safeContentPadding)
            )
        } else {
        Column(Modifier.fillMaxSize().padding(safeContentPadding).padding(horizontal = 6.dp, vertical = 7.dp)) {
            Ws15BackHeader(
                title = "Your Library",
                subtitle = "Browse your puzzle books",
                onBack = onBack,
                backLabel = "Back to Play",
                onPreviewOptions = if (showPreviewTools &&
                    (onToggleLayout != null || onToggleArt != null)) {
                    { previewToolsOpen = true }
                } else null
            )
            if (showPreviewTools && fieldNotesArt) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(if (emptyCabinetPreview) "Inspect the empty bookcase artwork"
                        else "Tap a spine to pull out a book.",
                        style = MaterialTheme.typography.bodyMedium, color = Muted,
                        modifier = Modifier.weight(1f).padding(start = 12.dp))
                    TextButton(
                        onClick = { emptyCabinetPreview = !emptyCabinetPreview },
                        modifier = Modifier.heightIn(min = 48.dp)
                            .testTag("bookcase-empty-background-preview")
                    ) { Text(if (emptyCabinetPreview) "Show books" else "Empty art") }
                    TextButton(
                        onClick = {
                            immersiveBooksPreview = true
                            emptyCabinetPreview = false
                        },
                        modifier = Modifier.testTag("ws16am-return-to-immersive")
                    ) { Text("New case") }
                }
            } else {
                Text("Tap a spine to pull out a book.",
                    style = MaterialTheme.typography.bodyMedium, color = Muted,
                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp))
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxWidth().weight(1f)
                    .testTag("bookcase-lazy-shelves")
            ) { page ->
                val first = page * capacity
                val pageBooks = catalog.books.drop(first).take(capacity)
                BoxWithConstraints(Modifier.fillMaxSize()
                    .testTag("bookcase-page-$page")) {
                    if (fieldNotesArt && emptyCabinetPreview) {
                        // WS16AK: six source-exact wood modules, no baked book art or
                        // clickable catalog objects in this controlled visual study.
                        WS16AKEmptyBookcaseBackground(Modifier.fillMaxSize())
                    } else {
                    BookcaseWoodParts(Modifier.fillMaxSize(), fieldNotesArt)
                    val tierHeight = (maxHeight - 65.dp).coerceAtLeast(100.dp) / 2
                    Column(Modifier.fillMaxSize()
                        .padding(start = 8.dp, end = 8.dp, top = 43.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.SpaceBetween) {
                        SpineOutShelfRow(page * 2, pageBooks.take(slotsPerShelf),
                            slotsPerShelf, slotWidth, tierHeight, fieldNotesArt,
                            onSelect = { selectedBookId = it })
                        SpineOutShelfRow(page * 2 + 1, pageBooks.drop(slotsPerShelf),
                            slotsPerShelf, slotWidth, tierHeight, fieldNotesArt,
                            onSelect = { selectedBookId = it })
                    }
                    }
                }
            }
            if (pageCount > 1) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = pager.currentPage > 0,
                        onClick = { scope.launch {
                            pager.animateScrollToPage(pager.currentPage - 1)
                        } }, modifier = Modifier.testTag("bookcase-previous-page")) {
                        Text("Previous")
                    }
                    Text("${pager.currentPage + 1} of $pageCount",
                        style = MaterialTheme.typography.labelMedium, color = Forest,
                        modifier = Modifier.padding(horizontal = 12.dp)
                            .testTag("bookcase-page-count"))
                    TextButton(enabled = pager.currentPage < pageCount - 1,
                        onClick = { scope.launch {
                            pager.animateScrollToPage(pager.currentPage + 1)
                        } }, modifier = Modifier.testTag("bookcase-next-page")) {
                        Text("Next")
                    }
                }
            }
            Text("${catalog.books.size}" +
                    (if (catalog.books.size == 1) " book" else " books") +
                    " in your library",
                style = MaterialTheme.typography.labelMedium, color = Muted,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                textAlign = TextAlign.Center)
        }
        } // end WS16AL QA scene vs existing interactive bookcase

        val chosen = selectedBookId?.let { catalog.book(it) }
        if (chosen != null) {
            BookcaseBookPreviewDialog(
                book = chosen,
                completed = BookProgressRules.completedCount(catalog, progress, chosen.id),
                total = catalog.pages(chosen.id).size,
                fieldNotesArt = fieldNotesArt,
                onDismiss = { selectedBookId = null },
                onOpen = {
                    selectedBookId = null
                    onOpenBook(chosen.id)
                }
            )
        }
        if (showPreviewTools && previewToolsOpen) {
            Ws15LibraryPreviewDialog(
                fieldNotesArt = fieldNotesArt,
                onToggleArt = onToggleArt,
                onToggleLayout = onToggleLayout,
                onDismiss = { previewToolsOpen = false },
                layoutActionLabel = "Browse by cover",
                onPreviousCabinet = if (fieldNotesArt && modularPreview &&
                    modularAssetsAvailable && packedCatalog
                ) {
                    { packedCatalog = false }
                } else null
            )
        }
    }
}

/** WS16BR: real native book preview in the existing painted paper frame. */
@Composable
private fun BookcaseBookPreviewDialog(
    book: PuzzleBook, completed: Int, total: Int, fieldNotesArt: Boolean,
    onDismiss: () -> Unit, onOpen: () -> Unit
) {
    val largeJacket = fieldNotesArt && hasClothEdition(book.theme) && LocalDensity.current.fontScale < 1.3f
    Dialog(onDismissRequest = onDismiss) {
        GridMatesIllustratedFrame(
            modifier = Modifier.fillMaxWidth().testTag("library-pulled-book-dialog"),
            variant = GridMatesFrameVariant.PANEL
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(book.title.removeSuffix(" · TEST BOOK"),
                    modifier = Modifier.fillMaxWidth(), color = Forest,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge)
                BookArt(book.theme, BookArtKind.COVER,
                    (if (largeJacket) Modifier.width(156.dp).height(224.dp)
                     else Modifier.width(128.dp).height(171.dp))
                        .testTag("library-pulled-cover-" + book.id),
                    fieldNotes = fieldNotesArt)
                Text(book.chapters.size.toString() +
                    (if (book.chapters.size == 1) " chapter" else " chapters") +
                    " · " + completed + " of " + total + " pages completed",
                    modifier = Modifier.fillMaxWidth(), color = Ink,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium)
                if (book.title.endsWith(" · TEST BOOK")) {
                    Text("TEST BOOK", color = Muted,
                        style = MaterialTheme.typography.labelSmall)
                }
                if (LocalDensity.current.fontScale >= 1.30f) {
                    Column(Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        GridMatesIllustratedPill("View pages", onOpen,
                            modifier = Modifier.fillMaxWidth()
                                .testTag("library-view-pages"))
                        TextButton(onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Back to shelf", color = Forest)
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismiss,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Back to shelf", color = Forest,
                                style = MaterialTheme.typography.labelLarge)
                        }
                        GridMatesIllustratedPill("View pages", onOpen,
                            modifier = Modifier.weight(1f)
                                .testTag("library-view-pages"))
                    }
                }
            }
        }
    }
}

/** Two complete physical shelf tiers inside each modular cabinet page. */
@Composable
private fun SpineOutShelfRow(
    index: Int, books: List<PuzzleBook>, slotsPerRow: Int,
    slotWidth: Dp, tierHeight: Dp, fieldNotesArt: Boolean,
    onSelect: (String) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(tierHeight)
        .testTag("bookcase-shelf-$index")) {
        // Tightly cropped 104x542 original spine sources: visible wood bindings
        // nearly fill each 48dp hit zone without nonuniform image distortion.
        val spineHeight = (maxHeight - 49.dp).coerceIn(75.dp, 235.dp)
        val spineWidth = (spineHeight * (104f / 542f))
            .coerceAtMost(slotWidth - 2.dp)
        val rowInset = ((maxWidth - (slotWidth * slotsPerRow)) / 2)
            .coerceAtLeast(0.dp)
        Row(Modifier.align(Alignment.BottomStart)
            .padding(start = rowInset, bottom = 35.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.Bottom) {
            for (slot in 0 until slotsPerRow) {
                val book = books.getOrNull(slot)
                if (book != null) {
                    Box(Modifier.width(slotWidth).height(spineHeight + 4.dp)
                        .semantics { contentDescription = "Pull out " +
                            book.title.removeSuffix(" · TEST BOOK") }
                        .clickable(role = Role.Button) { onSelect(book.id) }
                        .testTag("library-spine-" + book.id),
                        contentAlignment = Alignment.BottomCenter) {
                        BookcaseSpineArt(book.theme, fieldNotesArt,
                            Modifier.width(spineWidth).height(spineHeight)
                                .testTag("book-spine-" + book.id))
                    }
                } else {
                    val style = listOf("linen", "night", "burgundy")[
                        (index * slotsPerRow + slot) % 3]
                    Box(Modifier.width(slotWidth).height(spineHeight + 4.dp)
                        .semantics { contentDescription = "Future volume, coming soon" }
                        .testTag("library-future-volume-$index-$slot"),
                        contentAlignment = Alignment.BottomCenter) {
                        if (fieldNotesArt) {
                            BookcaseFutureSpineArt(style,
                                Modifier.width(spineWidth).height(spineHeight))
                        }
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .testTag("wooden-shelf-plank-$index")) {
            Ws16EStorybookShelf()
        }
    }
}
