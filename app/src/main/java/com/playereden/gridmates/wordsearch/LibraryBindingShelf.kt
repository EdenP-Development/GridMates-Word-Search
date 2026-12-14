package com.playereden.gridmates.wordsearch

import android.animation.ValueAnimator
import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.PuzzleBook
import com.playereden.gridmates.wordsearch.core.WordTheme
import kotlin.math.roundToInt

internal class LibraryBindingArt(
    val playable: Map<WordTheme, ImageBitmap>,
    val covers: Map<WordTheme, ImageBitmap>,
    val decorative: List<ImageBitmap>
)

@Composable
internal fun rememberLibraryBindingArt(themes: Set<WordTheme> = WordTheme.entries.toSet()): LibraryBindingArt? {
    val context = LocalContext.current
    return remember(context, themes) {
        runCatching {
            fun load(path: String): ImageBitmap =
                context.assets.open(path).use {
                    checkNotNull(BitmapFactory.decodeStream(it)).asImageBitmap()
                }
            LibraryBindingArt(
                themes.associateWith { theme ->
                    load(requireNotNull(matchedQaBookArtPath(theme, BookArtKind.SPINE)))
                },
                themes.mapNotNull { theme ->
                    runCatching {
                        val path = requireNotNull(matchedQaBookArtPath(theme, BookArtKind.COVER))
                        val original = requireNotNull(decodeBookArt(context, path))
                        val cropped = android.graphics.Bitmap.createBitmap(original, 0, 0,
                            original.width, coverHeightAboveShelf(original))
                        theme to cropped.asImageBitmap()
                    }.getOrNull()
                }.toMap(),
                listOf("tobacco", "auburn", "slate").map { load("ws35/spines/$it.png") }
            )
        }.getOrNull()
    }
}

@Composable
internal fun LibraryBindingShelf(
    books: List<PuzzleBook>,
    art: LibraryBindingArt,
    shelfIndex: Int,
    bookSlot: Dp,
    slotCount: Int,
    height: Dp,
    onBookSelected: (String) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        // Keep the same slot centers as the collection grows.
        // Keep the original slot centres and the 56 dp playable hit areas.
        // Fit the actual leather, not a fixed thumbnail inside another gutter.
        val decorativeCount = (slotCount - books.size).coerceAtLeast(0)
        val decorativeFinish = remember {
            ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                .69f, .11f, .02f, 0f, 0f,
                .05f, .75f, .02f, 0f, 0f,
                .05f, .11f, .68f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )))
        }
        val bindingHeight = (maxHeight - 6.dp).coerceAtLeast(12.dp)
        Row(
            Modifier.align(Alignment.BottomCenter)
                .testTag("ws35-binding-shelf-$shelfIndex"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            books.forEach { book ->
                val bitmap = art.playable.getValue(book.theme)
                val title = book.title.removeSuffix(" · TEST BOOK")
                val heightScale = when (book.theme) {
                    WordTheme.WOODLAND -> .98f
                    WordTheme.SPACE -> 1f
                    WordTheme.GARDEN -> .99f
                }
                val size = fittedBindingHeight(bitmap, bookSlot - 1.dp, bindingHeight) * heightScale
                val interaction = remember(book.id) { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val lift by animateFloatAsState(
                    if (pressed) 1f else 0f,
                    tween(if (ValueAnimator.areAnimatorsEnabled()) 140 else 0),
                    label = "library-binding"
                )
                Box(
                    Modifier.width(bookSlot).height(size.coerceAtLeast(48.dp))
                        .semantics { contentDescription = "Open $title" }
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = { onBookSelected(book.id) }
                        )
                        .testTag("ws16bh-spine-" + book.id),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    ShelfBinding(bitmap, size, title, lift)
                }
            }
            repeat(decorativeCount) { index ->
                val position = books.size + index
                val style = shelfIndex + position
                // Short bays hold two slim books in a placeholder slot. The
                // slot itself remains inert and can become one playable title.
                val pair = bindingHeight < bookSlot * 3.25f
                val copies = if (pair) 2 else 1
                val lane = bookSlot / copies
                Row(
                    Modifier.width(bookSlot).testTag("ws35-binding-blank-$shelfIndex-$position"),
                    verticalAlignment = Alignment.Bottom
                ) {
                    repeat(copies) { copy ->
                        val variant = style * copies + copy
                        val bitmap = art.decorative[variant % art.decorative.size]
                        val heightScale = when (variant % 4) {
                            0 -> .94f
                            1 -> .99f
                            2 -> .91f
                            else -> .97f
                        }
                        val size = fittedBindingHeight(bitmap, lane - 1.dp, bindingHeight) * heightScale
                        Box(Modifier.width(lane), contentAlignment = Alignment.BottomCenter) {
                            ShelfBinding(bitmap, size, finish = decorativeFinish)
                        }
                    }
                }
            }
        }
    }
}

private fun fittedBindingHeight(image: ImageBitmap, maxWidth: Dp, maxHeight: Dp): Dp =
    minOf(maxHeight, maxWidth * (image.height.toFloat() / image.width))

@Composable
private fun ShelfBinding(
    bitmap: ImageBitmap,
    height: Dp,
    title: String? = null,
    lift: Float = 0f,
    finish: ColorFilter? = null
) {
    val width = height * (bitmap.width.toFloat() / bitmap.height)
    Box(Modifier.size(width, height).offset(y = 2.dp)) {
        Canvas(Modifier.matchParentSize()) {
            val spread = 4.dp.toPx()
            val contact = 5.dp.toPx()
            val shadowColor = Color(0xFF160C07)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    0f to shadowColor.copy(alpha = .36f),
                    .68f to shadowColor.copy(alpha = .38f),
                    1f to Color.Transparent,
                    startX = size.width * .55f,
                    endX = size.width + spread
                ),
                topLeft = Offset(size.width * .55f, size.height * .035f),
                size = Size(size.width * .45f + spread, size.height * .98f),
                cornerRadius = CornerRadius(spread)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, shadowColor.copy(alpha = .75f - lift * .22f),
                        Color.Transparent),
                    startY = size.height - contact,
                    endY = size.height + contact
                ),
                topLeft = Offset(-spread, size.height - contact),
                size = Size(size.width + spread * 2, contact * 2),
                cornerRadius = CornerRadius(contact)
            )
        }
        Box(Modifier.fillMaxSize().graphicsLayer {
            translationY = -3.dp.toPx() * lift
            scaleX = 1f + .028f * lift
            scaleY = 1f + .028f * lift
        }) {
            Image(bitmap, contentDescription = null, contentScale = ContentScale.Fit,
                colorFilter = finish, modifier = Modifier.fillMaxSize())
            if (title != null) LibraryBindingTitle(title, width)
        }
    }
}

@Composable
private fun LibraryBindingTitle(title: String, bindingWidth: Dp) {
    val density = LocalDensity.current
    val fontSize = (bindingWidth * .34f).coerceIn(9.dp, 17.dp)
    val style = with(density) {
        TextStyle(
            color = Color(0xFFF9E1AF),
            fontSize = fontSize.toSp(),
            lineHeight = (fontSize * 1.2f).toSp(),
            fontFamily = GridMatesStoryTypeface,
            fontWeight = FontWeight.SemiBold,
            shadow = Shadow(Color(0xB9231608), Offset(0f, 1.dp.toPx()), 1.dp.toPx())
        )
    }
    Layout(
        content = {
            Text(title, modifier = Modifier.clearAndSetSemantics { },
                style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        modifier = Modifier.fillMaxSize()
    ) { children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val label = children.single().measure(Constraints(maxWidth = (height * .51f).roundToInt()))
        layout(width, height) {
            // Center rotated text on the leather face, inside the raised edge.
            label.placeWithLayer(
                (width * .44f - label.width / 2f).roundToInt(),
                (height * .58f - label.height / 2f).roundToInt()
            ) { rotationZ = 90f }
        }
    }
}


/** A single display copy above two smaller books. Empty positions contain
 * only unlettered leather. All destinations use the original catalog ID. */
@Composable
internal fun DisplayBookShelf(
    books: List<PuzzleBook>, art: LibraryBindingArt, tier: Int, height: Dp,
    onBookSelected: (String) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)
        .testTag("display-shelf-$tier")) {
        val bay = maxWidth
        val usable = (maxHeight - 8.dp).coerceAtLeast(48.dp)
        // Preserve the original 480 x 640 proportions. The covers have a
        // transparent top margin. Anchor the visible bottom on the wood.
        val coverWidth = minOf(usable * .83f, bay * (if (tier == 0) .67f else .49f))
        val flank = (bay - coverWidth * (if (tier == 0) 1 else 2)) / 2
        Canvas(Modifier.matchParentSize()) {
            // Reflected light below the crown, with darker recessed corners.
            drawRect(Brush.radialGradient(
                listOf(Color(0x55FFBC57), Color.Transparent),
                center = Offset(size.width / 2, size.height * .08f),
                radius = size.width * .60f))
            drawRect(Brush.horizontalGradient(
                0f to Color(0xA01F0B03), .12f to Color.Transparent,
                .88f to Color.Transparent, 1f to Color(0xA01F0B03)))
            drawRect(Brush.verticalGradient(
                0f to Color(0x451B0A04), .16f to Color.Transparent,
                .72f to Color.Transparent, 1f to Color(0x781B0A04)))
        }
        Row(Modifier.align(Alignment.BottomCenter), verticalAlignment = Alignment.Bottom) {
            DisplayFill(art, flank, usable, tier * 5, "display-left-$tier")
            repeat(if (tier == 0) 1 else 2) { slot ->
                val book = books.getOrNull(slot)
                if (book == null) {
                    DisplayFill(art, coverWidth, usable, 1 + slot * 3, "display-blank-$tier-$slot")
                } else {
                    val interaction = remember(book.id) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val lift by animateFloatAsState(if (pressed) 1f else 0f,
                        tween(if (ValueAnimator.areAnimatorsEnabled()) 110 else 0),
                        label = "display-cover")
                    val cover = art.covers.getValue(book.theme)
                    val title = book.title.removeSuffix(" · TEST BOOK")
                    Box(Modifier.width(coverWidth).height(minOf(usable, coverWidth * (cover.height.toFloat() / cover.width)))
                        .semantics { contentDescription = "Open $title" }
                        .clickable(interactionSource = interaction, indication = null,
                            role = Role.Button, onClick = { onBookSelected(book.id) })
                        .testTag("ws16bh-spine-" + book.id),
                        contentAlignment = Alignment.BottomCenter) {
                        Canvas(Modifier.matchParentSize()) {
                            drawOval(Color(0xA3180904), Offset(-2.dp.toPx(), size.height - 7.dp.toPx()),
                                Size(size.width + 4.dp.toPx(), 10.dp.toPx()))
                        }
                        Image(cover, contentDescription = null, alignment = Alignment.BottomCenter,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().testTag("display-cover-" + book.id)
                                .graphicsLayer {
                                    translationY = 2.dp.toPx() - lift * 4.dp.toPx()
                                    scaleX = 1f + .018f * lift
                                    scaleY = scaleX
                                })
                    }
                }
            }
            DisplayFill(art, flank, usable, tier * 5 + 2, "display-right-$tier")
        }
    }
}

@Composable
private fun DisplayFill(art: LibraryBindingArt, width: Dp, height: Dp, seed: Int, tag: String) {
    if (width < 16.dp) {
        Box(Modifier.width(width))
        return
    }
    val count = (width.value / (height.value * .21f)).roundToInt().coerceIn(1, 8)
    val lane = width / count
    Row(Modifier.width(width).testTag(tag), verticalAlignment = Alignment.Bottom) {
        repeat(count) { i ->
            val index = seed + i
            val bitmap = art.decorative[index % art.decorative.size]
            val scale = when (index % 4) {
                0 -> .94f
                1 -> .99f
                2 -> .90f
                else -> .97f
            }
            val size = fittedBindingHeight(bitmap, lane - 1.dp, height * .88f) * scale
            Box(Modifier.width(lane), contentAlignment = Alignment.BottomCenter) {
                ShelfBinding(bitmap, size, finish = ColorFilter.tint(
                    Color(0xFFBBA695), androidx.compose.ui.graphics.BlendMode.Modulate))
            }
        }
    }
}
