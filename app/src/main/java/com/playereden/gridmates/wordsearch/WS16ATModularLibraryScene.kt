package com.playereden.gridmates.wordsearch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.PuzzleBook
import kotlinx.coroutines.launch

/**
 * WS16AT: real catalog + independent home shelves within an independent five-piece
 * cabinet. Zero permanent shelves, plaques, books or labels in shell artwork.
 * Experimental renderer is not enabled until all actual ws16as shell bytes exist.
 * Reuses WS16AMSpineBay for actual accessible real-book/blank hit slots.
 */
private val ws16atShell = listOf(
    "top_crown", "left_pilaster", "recessed_backboard",
    "right_pilaster", "bottom_base"
)

internal fun hasWs16atCabinetArt(context: Context): Boolean = runCatching {
    val available = context.assets.list("ws16as/shell")?.toSet() ?: emptySet()
    ws16atShell.all { "$it.png" in available }
}.getOrDefault(false)

internal fun hasWs16baCabinetArt(context: Context): Boolean = runCatching {
    val available = context.assets.list("ws16ba/shell")?.toSet() ?: emptySet()
    ws16atShell.all { "$it.png" in available }
}.getOrDefault(false)

private fun ws16atLoad(context: Context, name: String, highRes: Boolean): Bitmap? = runCatching {
    val folder = if (highRes) "ws16ba/shell" else "ws16as/shell"
    context.assets.open("$folder/$name.png").use { BitmapFactory.decodeStream(it) }
}.getOrNull()

/**
 * Architectural paint is split into TWO compositing passes.
 * The dark planks are behind the real shelves and book spines; carved columns,
 * crown and base are in FRONT so shelves never appear pasted over pilasters.
 * Middle layers use aspect-preserving crops on tall phones, instead of elongating carvings, ivy and wood grain.
 * Each raster is an independent, source-accurate piece; no UI or shelf pixels
 * have been painted into the cabinet assets.
 */
@Composable
private fun WS16ATCabinetLayers(
    foreground: Boolean, modifier: Modifier = Modifier, woodFilter: ColorFilter? = null
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier.testTag(if (foreground)
        "ws16at-front-woodwork" else "ws16at-five-part-shell")) {
        // New 1024×2298 source downscales cleanly on portrait phones;
        // retain the original art for landscape or missing QA candidates.
        val highRes = hasWs16baCabinetArt(context) &&
            maxHeight >= maxWidth * 1.7f
        val artwork = remember(context, highRes, foreground) {
            // The pager sits between two layers. Decode each piece only in its own layer.
            ws16atShell.filter { name ->
                if (foreground) name != "recessed_backboard" else name == "recessed_backboard"
            }.associateWith { ws16atLoad(context, it, highRes) }
        }
        val middleScale = if (highRes) ContentScale.FillBounds else ContentScale.Crop
        val crownHeight = (maxWidth * (198f / 602f))
            .coerceAtMost(maxHeight * 0.25f)
        val baseHeight = (maxWidth * (108f / 602f))
            .coerceAtMost(maxHeight * 0.15f)
        val leftWidth = if (panel != null) maxWidth * .10f else maxWidth * (126f / 602f)
        val rightWidth = if (panel != null) maxWidth * .10f else maxWidth * (120f / 602f)
        val backWidth = (maxWidth - leftWidth - rightWidth).coerceAtLeast(1.dp)
        val middleHeight = (maxHeight - crownHeight - baseHeight).coerceAtLeast(1.dp)

        if (!foreground) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(if (woodFilter == null) Color(0xFF753A1A) else Color(0xFF60402F))
            }
            artwork["recessed_backboard"]?.let { bitmap ->
                Image(bitmap.asImageBitmap(), contentDescription = null,
                    contentScale = middleScale,
                    colorFilter = woodFilter,
                    modifier = Modifier.align(Alignment.TopStart)
                        .offset(x = leftWidth, y = crownHeight)
                        .width(backWidth).height(middleHeight))
            }
        } else {
            artwork["left_pilaster"]?.let { bitmap ->
                Image(bitmap.asImageBitmap(), contentDescription = null,
                    contentScale = middleScale,
                    colorFilter = woodFilter,
                    modifier = Modifier.align(Alignment.TopStart)
                        .offset(y = crownHeight)
                        .width(leftWidth).height(middleHeight))
            }
            artwork["right_pilaster"]?.let { bitmap ->
                Image(bitmap.asImageBitmap(), contentDescription = null,
                    contentScale = middleScale,
                    colorFilter = woodFilter,
                    modifier = Modifier.align(Alignment.TopEnd)
                        .offset(y = crownHeight)
                        .width(rightWidth).height(middleHeight))
            }
            artwork["top_crown"]?.let { bitmap ->
                Image(bitmap.asImageBitmap(), contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    colorFilter = woodFilter,
                    modifier = Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth().height(crownHeight))
            }
            artwork["bottom_base"]?.let { bitmap ->
                Image(bitmap.asImageBitmap(), contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    colorFilter = woodFilter,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth().height(baseHeight)
                        .testTag("ws16at-cabinet-base"))
            }
        }
    }
}

@Composable
internal fun WS16ATModularLibraryScene(
    books: List<PuzzleBook>,
    onBack: () -> Unit,
    onBookSelected: (String) -> Unit,
    onPreviousArt: (() -> Unit)?,
    initialPage: Int = 0,
    onPageChanged: (Int) -> Unit = {},
    safeContentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    packedCatalog: Boolean = false
) {
    val density = LocalDensity.current
    // Only published catalog themes need playable spines; decorative art is shared.
    val bindingArt = if (packedCatalog) rememberLibraryBindingArt(books.map { it.theme }.toSet()) else null
    val panel = if (bindingArt != null) clothImage("ws35/cloth/daisy-case-v1.png") else null
    val woodFilter = if (packedCatalog) remember(bindingArt) {
        val matrix = if (bindingArt != null) storybookWalnut() else ColorMatrix().apply { setToSaturation(0.50f) }
        ColorFilter.colorMatrix(matrix)
    } else null
    BoxWithConstraints(modifier.fillMaxSize().testTag("ws16at-modular-library")) {
        val hitSlot = if (density.fontScale >= 1.65f) 54.dp else 48.dp
        val leftWidth = if (panel != null) maxWidth * .10f else maxWidth * (126f / 602f)
        val rightWidth = if (panel != null) maxWidth * .10f else maxWidth * (120f / 602f)
        val cabinetPortrait = hasWs16baCabinetArt(LocalContext.current) &&
            maxHeight >= maxWidth * 1.7f
        // WS16BH: narrow *real* bindings pack together on tall portrait
        // screens. Keep a slightly larger slot for increased font scaling.
        // Short/landscape layouts preserve the previous ordinary spine flow.
        val densePortrait = cabinetPortrait
        val usePackedRows = packedCatalog || densePortrait
        // Real and decorative bindings share nonoverlapping 48dp+ hit cells.
        val packedSlot = if (density.fontScale >= 1.65f) 52.dp else 48.dp
        val catalogSlot = when {
            panel != null -> if (density.fontScale >= 1.65f) 56.dp else 53.dp
            bindingArt != null -> 56.dp
            else -> packedSlot
        }
        val activeSlot = if (usePackedRows) catalogSlot else hitSlot
        val shoulder = if (panel != null) 4.dp else 0.dp
        val slots = ((maxWidth - leftWidth - rightWidth - shoulder * 2).value / activeSlot.value)
            .toInt().coerceIn(1, 12)
        val tierCount = when {
            maxHeight < 480.dp -> 1
            // WS16BI: third tier ONLY when each book remains tall enough.
            // At ordinary phone heights use two real shelves and pagination.
            // In the playable cabinet, adding a book fills a slot without moving shelves.
            packedCatalog && maxHeight >= (if (densePortrait) 960.dp else 830.dp) -> 3
            densePortrait && maxHeight >= 960.dp && books.size > slots -> 3
            !densePortrait && maxHeight >= 830.dp && books.size > 2 * slots -> 3
            else -> 2
        }
        // The archived preview includes two decorative display cases.
        // In the playable catalog, each swipe reaches another case of real titles.
        val capacity = slots * tierCount
        val realPageCount = maxOf(1, (books.size + capacity - 1) / capacity)
        val futureBookcaseCount = if (densePortrait && !packedCatalog) 2 else 0
        val pages = realPageCount + futureBookcaseCount
        // WS16BD: a sparse portrait collection should showcase the REAL
        // books across both shelves, not give half the cabinet to fake volumes.
        // Once there are more than one full row, return to catalog-order paging.
        val balancedSparseLayout = !usePackedRows && tierCount == 2 &&
            maxHeight >= maxWidth * 1.7f &&
            realPageCount == 1 && books.size in 2..slots
        // WS16BP: re-enter on the same real shelf after inspecting a volume.
        // Clamp safely if the book catalog or viewport now offers fewer pages.
        val pager = rememberPagerState(
            initialPage = initialPage.coerceIn(0, pages - 1),
            pageCount = { pages }
        )
        LaunchedEffect(pager.currentPage) { onPageChanged(pager.currentPage) }
        val scope = rememberCoroutineScope()
        val top = (maxWidth * (198f / 602f)).coerceAtMost(maxHeight * 0.25f)
        val bottom = (maxWidth * (108f / 602f)).coerceAtMost(maxHeight * 0.15f)
        // WS16BN: translate the entire two-shelf stage downward as one unit.
        // Raise neither the banner nor an individual shelf. The pager follows
        // into the unused lower cabinet bay, retaining its woodwork clearance.
        // Clamp the drop where the base/cabinet is shorter on narrow phones.
        val stageDrop = if (densePortrait) 18.dp else 0.dp
        val pagerDrop = if (densePortrait)
            22.dp.coerceAtMost((bottom - 32.dp).coerceAtLeast(0.dp))
            else 0.dp
        val titleTop = (top - 88.dp).coerceAtLeast(12.dp)
        val libraryTitle = "Your Library"
        val titleSideInset = 66.dp
        val direction = LocalLayoutDirection.current
        val titleLane = maxWidth - safeContentPadding.calculateLeftPadding(direction) -
            safeContentPadding.calculateRightPadding(direction) - titleSideInset * 2
        val titleTextWidth = rememberTextMeasurer().measure(
            text = AnnotatedString(libraryTitle),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1, softWrap = false
        ).size.width
        val titleWidth = with(density) { titleTextWidth.toDp() } + CarvedTitleSidePadding * 2
        val wideTitle = packedCatalog && (density.fontScale >= 1.65f || titleWidth > titleLane)
        val plaqueTop = if (wideTitle) 70.dp else titleTop
        var titleHeightPx by remember { mutableIntStateOf(0) }
        val headerBottom = safeContentPadding.calculateTopPadding() + plaqueTop +
            with(density) { titleHeightPx.toDp() }
        val stageTop = if (packedCatalog) maxOf(
            top + stageDrop, headerBottom + 12.dp
        ) else top + stageDrop
        val stageBottom = bottom - pagerDrop
        val available = (maxHeight - stageTop - stageBottom).coerceAtLeast(1.dp)
        // WS16BK: the bottom count plaque is gone. Reserve a bookcase pager
        // mounting bay outside the shelf plane, never overlapping woodwork.
        val shelfContactDepth = 42.dp
        val shelfOverhang = if (cabinetPortrait || packedCatalog) {
            ((maxWidth - leftWidth - rightWidth).coerceAtLeast(1.dp) *
                (125f / 586f)).coerceIn(42.dp, 72.dp) - shelfContactDepth
        } else 0.dp
        val pagerGap = if (density.fontScale >= 1.65f) 8.dp else 12.dp
        val pagerRailBudget = 62.dp
        val showPager = pages > 1
        val pagerControlsHeight = if (showPager || !packedCatalog) pagerGap + pagerRailBudget else 0.dp
        // The pager extends behind the base artwork, but the entire painted
        // shelf and its brackets need to end above that join.
        val pagerBayHeight = shelfOverhang + maxOf(pagerControlsHeight, pagerDrop + 6.dp)
        val shelfTierSpace = (available - pagerBayHeight).coerceAtLeast(1.dp)
        val tierHeights = if (usePackedRows) {
            // Preserve the pager bay with three live shelves too; a raw
            // stage-height division would push the bottom shelf into it.
            List(tierCount) { shelfTierSpace / tierCount }
        } else if (balancedSparseLayout) listOf(
            shelfTierSpace * 0.50f, shelfTierSpace * 0.50f
        ) else if (tierCount == 2) listOf(
            shelfTierSpace * 0.54f, shelfTierSpace * 0.46f
        ) else List(tierCount) { available / tierCount }

        // Preserve the lighting shared by the backboard, crown, and base.
        if (panel != null) {
            Image(panel, null, Modifier.fillMaxSize().testTag("illustrated-cabinet"),
                contentScale = ContentScale.FillBounds)
            CabinetInterior(Modifier.fillMaxSize().padding(horizontal = leftWidth,
                vertical = maxHeight * .055f))
        } else WS16ATCabinetLayers(foreground = false, modifier = Modifier.fillMaxSize(),
            woodFilter = woodFilter)
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize()
                .padding(start = leftWidth, end = rightWidth,
                    top = stageTop, bottom = stageBottom)
                .testTag("ws16at-bookcase-pages")
        ) { page ->
            val isFutureBookcase = densePortrait && page >= realPageCount
            val pageBooks = if (isFutureBookcase) emptyList() else
                books.drop(page * capacity).take(capacity)
            Column(Modifier.fillMaxSize()
                .testTag(if (isFutureBookcase) "ws16bk-future-bookcase-$page"
                         else "ws16at-page-$page")) {
                repeat(tierCount) { tier ->
                    val shelfIndex = page * tierCount + tier
                    val shelfBooks = if (balancedSparseLayout) {
                        val topBooks = (pageBooks.size + 1) / 2
                        if (tier == 0) pageBooks.take(topBooks) else pageBooks.drop(topBooks)
                    } else pageBooks.drop(tier * slots).take(slots)
                    val tierHeight = tierHeights[tier]
                    Box(Modifier.fillMaxWidth().height(tierHeight)
                        .testTag("ws16at-movable-shelf-$shelfIndex")) {
                        if (panel != null) {
                            RecessedShelf(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .height(52.dp).testTag("ws16bi-mounted-shelf"))
                        }
                        if (bindingArt != null) {
                            LibraryBindingShelf(
                                books = shelfBooks,
                                art = bindingArt,
                                shelfIndex = shelfIndex,
                                bookSlot = catalogSlot,
                                slotCount = slots,
                                height = (tierHeight - shelfContactDepth).coerceAtLeast(54.dp),
                                onBookSelected = onBookSelected
                            )
                        } else if (usePackedRows) {
                            WS16BHDenseSpineBay(
                                books = shelfBooks,
                                shelfIndex = shelfIndex,
                                slot = packedSlot,
                                height = (tierHeight - shelfContactDepth)
                                    .coerceAtLeast(54.dp),
                                onBookSelected = onBookSelected,
                                maxSlots = slots,
                                showDecorativeBlanks = true,
                                fullPlaceholderShelf = isFutureBookcase,
                                fillShelf = packedCatalog
                            )
                        } else {
                            // Exact previous renderer remains a rollback for
                            // landscape and small-screen cabinet layouts.
                            WS16AMSpineBay(
                                books = shelfBooks,
                                shelfIndex = shelfIndex,
                                slots = if (balancedSparseLayout) shelfBooks.size else slots,
                                slot = if (balancedSparseLayout) 60.dp else hitSlot,
                                height = (tierHeight - shelfContactDepth)
                                    .coerceAtLeast(60.dp),
                                headClearance = if (balancedSparseLayout) 34.dp else 10.dp,
                                futureTreatment = true,
                                showFutureVolumes = false,
                                useCleanSpines = cabinetPortrait,
                                useCurvedSpines = cabinetPortrait,
                                drawContactShadow = cabinetPortrait,
                                onBookSelected = onBookSelected
                            )
                        }
                        if (panel == null) Box(Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .testTag("ws16at-home-shelf-$shelfIndex")) {
                            if (cabinetPortrait || packedCatalog) {
                                Ws16BIMountedCabinetShelf(colorFilter = woodFilter)
                            } else {
                                Ws16EStorybookShelf()
                            }
                        }
                        // An entirely empty catalog may show an upcoming
                        // section; never compete with a real player's books.
                        if (!packedCatalog && !cabinetPortrait && tier > 0 && pageBooks.isEmpty()) {
                            WS16BIAdaptivePlaque(
                                label = "Coming soon", title = false, styled = cabinetPortrait,
                                modifier = Modifier.align(Alignment.TopCenter)
                                    .padding(top = 14.dp)
                                    .testTag("ws16bb-upcoming-label")
                            )
                        }
                    }
                }
                // Keep the carved lower apron clear. Bookcase navigation is
                // rendered once as an overlay, NOT duplicated in every page.
                if (tierCount >= 2) {
                    Spacer(Modifier.height(pagerBayHeight)
                        .testTag("ws16bk-navigation-bay"))
                }
            }
        }
        // Carved woodwork overlays the working shelf sprites at the real edges.
        if (panel == null) WS16ATCabinetLayers(foreground = true, modifier = Modifier.fillMaxSize(),
            woodFilter = woodFilter)
        // Only controls respect Android safe insets. The cabinet wood and live
        // shelf/book stage remain full-bleed behind visible or gesture bars.
        Box(Modifier.fillMaxSize().padding(safeContentPadding)
            .testTag("ws16aw-safe-overlays")) {
        val titleModifier = Modifier.align(Alignment.TopCenter)
                .then(
                    if (wideTitle) {
                        // Allow the full title below the Back and menu buttons.
                        Modifier.padding(start = 16.dp, top = plaqueTop, end = 16.dp)
                            .fillMaxWidth()
                    } else {
                        Modifier.padding(start = titleSideInset, end = titleSideInset, top = plaqueTop)
                    }
                )
                .onSizeChanged { titleHeightPx = it.height }
                .testTag("ws16at-library-title")
        if (panel != null) {
            val edge = RoundedCornerShape(14.dp)
            Text(libraryTitle, modifier = titleModifier
                .background(Color(0xFF205235), edge).border(2.dp, Color(0xFFF4BC50), edge)
                .padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                fontFamily = GridMatesStoryTypeface, textAlign = TextAlign.Center,
                color = Color(0xFFFFEAC0))
        } else WS16BIAdaptivePlaque(
            label = libraryTitle, title = true, styled = cabinetPortrait || wideTitle,
            modifier = titleModifier
        )
        WS16BIAdaptiveControl(
            styled = cabinetPortrait,
            glyph = Ws16AZCabinetGlyph.BACK,
            description = "Back to Play", onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart)
                .padding(start = 9.dp, top = 10.dp)
                .testTag("ws16at-back")
        )
        if (showPager) {
            // WS16BN: lower the entire rail with the book stage, while still
            // reserving clearance from the carved cabinet base and safe bars.
            // Swipe and these native controls move the same real pager.
            WS16BKBookcasePager(
                currentPage = pager.currentPage,
                pageCount = pages,
                styled = cabinetPortrait,
                onPrevious = {
                    if (pager.currentPage > 0) scope.launch {
                        pager.animateScrollToPage(pager.currentPage - 1)
                    }
                },
                onNext = {
                    if (pager.currentPage < pages - 1) scope.launch {
                        pager.animateScrollToPage(pager.currentPage + 1)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = (bottom - pagerDrop - 12.dp).coerceAtLeast(12.dp))
                    .testTag("ws16at-pagination")
            )
        }
        if (onPreviousArt != null) {
            WS16BIAdaptiveControl(
                styled = cabinetPortrait,
                glyph = Ws16AZCabinetGlyph.ART_OPTIONS,
                description = if (packedCatalog) "Library options" else "Previous Library artwork",
                onClick = onPreviousArt,
                modifier = Modifier.align(Alignment.TopEnd)
                    .padding(end = 9.dp, top = 10.dp)
                    .testTag("ws16at-previous-art")
            )
        }
        } // inset overlay only; original shell fills the outer Box
    }
}
