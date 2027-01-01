package com.playereden.gridmates.wordsearch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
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
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.PuzzleBook
import com.playereden.gridmates.wordsearch.core.WordTheme
import kotlin.math.roundToInt

private val blankFinishes = listOf("tobacco", "auburn", "slate")

internal class LibraryBindingArt(
    val playable: Map<WordTheme, ImageBitmap>,
    val decorative: List<ImageBitmap>,
    val illustrated: Boolean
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
            val bound = context.assets.list("ws35/bound-v1").orEmpty().isNotEmpty()
            LibraryBindingArt(
                themes.associateWith { theme ->
                    if (bound) load("ws35/bound-v1/${theme.name.lowercase()}.png")
                    else load(requireNotNull(matchedQaBookArtPath(theme, BookArtKind.SPINE)))
                },
                blankFinishes.map { load(if (bound) "ws35/bound-v1/$it.png" else "ws35/spines/$it.png") },
                bound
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
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)
        .padding(horizontal = if (art.illustrated) 4.dp else 0.dp)) {
        // Round down once so the last lane never absorbs a rounding error.
        val density = LocalDensity.current
        val bindingHeight = (maxHeight - 6.dp).coerceAtLeast(12.dp)
        val baseLane = with(density) {
            if (art.illustrated) (constraints.maxWidth / slotCount).toDp()
            else minOf((constraints.maxWidth / slotCount).toDp(), bookSlot * 1.25f,
                (bindingHeight * .255f).coerceAtLeast(48.dp))
        }
        val illustrated = art.illustrated
        // Each pair trades the same whole pixels. Width depends only on the slot,
        // so replacing a blank cannot move a neighbour or reduce the 48dp tap area.
        val variation = with(density) {
            if (illustrated) minOf(2.dp.roundToPx(),
                (baseLane.roundToPx() - 48.dp.roundToPx()).coerceAtLeast(0)).toDp()
            else 0.dp
        }
        fun lane(position: Int): Dp = when {
            position == slotCount - 1 && slotCount % 2 == 1 -> baseLane
            (position + shelfIndex) % 2 == 0 -> baseLane + variation
            else -> baseLane - variation
        }
        val decorativeCount = (slotCount - books.size).coerceAtLeast(0)
        val decorativeFinish = remember {
            ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                .69f, .11f, .02f, 0f, 0f,
                .05f, .75f, .02f, 0f, 0f,
                .05f, .11f, .68f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )))
        }
        Row(
            Modifier.align(Alignment.BottomCenter)
                .testTag("ws35-binding-shelf-$shelfIndex"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            books.forEachIndexed { position, book ->
                val laneWidth = lane(position)
                val bitmap = art.playable.getValue(book.theme)
                val title = book.title.removeSuffix(" · TEST BOOK")
                val heightScale = if (illustrated) when (book.theme) {
                    WordTheme.WOODLAND -> .96f
                    WordTheme.SPACE -> 1f
                    WordTheme.GARDEN -> .92f
                } else when (book.theme) {
                    WordTheme.WOODLAND -> .98f
                    WordTheme.SPACE -> 1f
                    WordTheme.GARDEN -> .99f
                }
                val size = fittedBindingHeight(bitmap, baseLane, bindingHeight) * heightScale
                val interaction = remember(book.id) { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val lift by animateFloatAsState(
                    if (pressed) 1f else 0f,
                    tween(if (ValueAnimator.areAnimatorsEnabled()) 140 else 0),
                    label = "library-binding"
                )
                Box(
                    Modifier.width(laneWidth).height(size.coerceAtLeast(48.dp))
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
                    ShelfBinding(bitmap, size, title, lift, cloth = if (illustrated) book.theme else null,
                        lane = if (illustrated) laneWidth else null)
                }
            }
            if (decorativeCount > 0) {
                // One accessible action per group. Blanks never enter onBookSelected.
                var preview by remember(shelfIndex, books.size) { mutableStateOf<Int?>(null) }
                val first = shelfIndex + books.size
                Row(
                    Modifier.testTag("future-bindings-$shelfIndex")
                        .semantics { contentDescription = "Untitled books · Coming Soon" }
                        .clickable(role = Role.Button) { preview = first },
                    verticalAlignment = Alignment.Bottom
                ) {
                    repeat(decorativeCount) { index ->
                        val position = books.size + index
                        val laneWidth = lane(position)
                        val variant = first + index
                        val bitmap = art.decorative[variant % art.decorative.size]
                        val scale = if (illustrated) when (variant % 4) {
                            0 -> .89f
                            1 -> .98f
                            2 -> .87f
                            else -> .94f
                        } else when (variant % 4) {
                            0 -> .97f
                            1 -> 1f
                            2 -> .94f
                            else -> .99f
                        }
                        val size = fittedBindingHeight(bitmap, baseLane, bindingHeight) * scale
                        // Touch selects the actual finish. Keyboard and TalkBack use the
                        // group's first book without repeating identical actions.
                        Box(Modifier.width(laneWidth).testTag("ws35-binding-blank-$shelfIndex-$position")
                            .pointerInput(variant) { detectTapGestures { preview = variant } },
                            contentAlignment = Alignment.BottomCenter) {
                            ShelfBinding(bitmap, size, finish = decorativeFinish,
                                lane = if (illustrated) laneWidth else null)
                        }
                    }
                }
                preview?.let { variant ->
                    val index = variant % art.decorative.size
                    FutureVolume(if (illustrated) index else null, blankFinishes[index], art.decorative[index], decorativeFinish) {
                        preview = null
                    }
                }
            }
        }
    }
}

@Composable
private fun FutureVolume(blank: Int?, name: String, binding: ImageBitmap, finish: ColorFilter, close: () -> Unit) {
    // The public Woodland package keeps its approved assets until art promotion.
    val context = LocalContext.current
    val cover = if (blank != null) null else remember(context, name) {
        try {
            context.assets.open("ws35/blank-covers/$name.png").use {
                BitmapFactory.decodeStream(it)?.asImageBitmap()
            }
        } catch (_: java.io.IOException) {
            null
        }
    }
    Dialog(onDismissRequest = close) {
        val paper = Color(0xFFFFF0CE)
        val ink = Color(0xFF40291C)
        val edge = RoundedCornerShape(16.dp)
        Column(
            Modifier.testTag("future-volume").background(paper, edge)
                .border(3.dp, Color(0xFFA97838), edge)
                .verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (blank != null) {
                Box(Modifier.size(104.dp, 148.dp).testTag("blank-cover-$name")) {
                    BlankJacket(blank, 104.dp)
                }
            } else if (cover != null) {
                Image(cover, null, Modifier.height(148.dp).testTag("blank-cover-$name"),
                    contentScale = ContentScale.Fit)
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Image(binding, null, Modifier.height(128.dp), colorFilter = finish)
                Box(Modifier.size(88.dp, 124.dp)
                    .background(Brush.horizontalGradient(listOf(
                        Color(0xFF35251D), Color(0xFF795338), Color(0xFF583824)
                    )), RoundedCornerShape(4.dp))
                    .padding(7.dp).border(1.dp, Color(0xFFC29C62), RoundedCornerShape(3.dp)))
            }
            Text("Coming Soon", color = ink, fontFamily = GridMatesStoryTypeface,
                style = MaterialTheme.typography.headlineSmall)
            Text("Your library is growing. This spot is saved for a new puzzle book.", color = ink)
            GridMatesIllustratedPill("Return to Library", close)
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
    finish: ColorFilter? = null,
    cloth: WordTheme? = null,
    lane: Dp? = null
) {
    val width = lane ?: (height * (bitmap.width.toFloat() / bitmap.height))
    Box(Modifier.size(width, height).offset(y = 2.dp)) {
        Canvas(Modifier.matchParentSize()) {
            if (lane != null) {
                val radius = size.width * .18f
                // Diffuse shadow behind the book and a smaller footprint on the shelf.
                for (step in 1..4) {
                    val blur = step * 1.25.dp.toPx()
                    drawRoundRect(Color(0x10300F03), Offset(3.dp.toPx() - blur, -blur),
                        Size(size.width + blur * 2, size.height + blur),
                        CornerRadius(radius + blur))
                }
                val contact = 3.dp.toPx()
                drawOval(Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xFF421806).copy(alpha = .50f - lift * .2f),
                        Color.Transparent),
                    startY = size.height - contact, endY = size.height + contact
                ), Offset(0f, size.height - contact), Size(size.width, 2 * contact))
                // The free-standing bindings below use a wider shadow than these packed slots.
                return@Canvas
            }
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
        }.drawWithContent {
            drawContent()
            if (lane != null) {
                // One lighting pass over type, emblem and cloth. Keep the page edges clear.
                val cap = size.height * .06f
                drawRoundRect(Brush.horizontalGradient(
                    0f to Color(0x801E0901), .10f to Color.Transparent,
                    .25f to Color(0x18FFF1BD), .55f to Color.Transparent,
                    .84f to Color(0x17220902), 1f to Color(0x9A230B02)
                ), Offset(0f, cap), Size(size.width, size.height - cap),
                    CornerRadius(size.width * .12f))
            }
        }) {
            if (lane != null) {
                Image(bitmap, null, Modifier.fillMaxSize().testTag("bound-spine-" +
                    (cloth?.name?.lowercase() ?: "blank")), contentScale = ContentScale.FillBounds)
                if (cloth != null) {
                    Emblem(cloth, Modifier.align(Alignment.TopCenter).padding(top = height * .17f)
                        .size(minOf(width * .77f, height * .205f)))
                }
            }
            else Image(bitmap, contentDescription = null, contentScale = ContentScale.Fit,
                colorFilter = finish, modifier = Modifier.fillMaxSize())
            if (title != null) LibraryBindingTitle(title, width, height, lane != null)
        }
    }
}

@Composable
private fun LibraryBindingTitle(title: String, bindingWidth: Dp, bindingHeight: Dp, bound: Boolean) {
    val density = LocalDensity.current
    val fontSize = (bindingWidth * .37f).coerceIn(9.dp, 17.dp)
    val originalStyle = with(density) {
        TextStyle(
            color = Color(0xFFF9E1AF),
            fontSize = fontSize.toSp(),
            lineHeight = (fontSize * 1.2f).toSp(),
            fontFamily = GridMatesStoryTypeface,
            fontWeight = FontWeight.Bold,
            shadow = Shadow(Color(0xB9231608), Offset(0f, 1.dp.toPx()), 1.dp.toPx())
        )
    }
    // Short screens constrain the length of the rotated imprint, independently of lane width.
    val fraction = if (bound) .46f else .51f
    val style = if (bound) {
        val measured = rememberTextMeasurer().measure(
            AnnotatedString(title), style = originalStyle, softWrap = false, maxLines = 1
        ).size.width.coerceAtLeast(1)
        with(density) {
            val scale = ((bindingHeight.toPx() * fraction - 2f) / measured).coerceIn(0f, 1f)
            val fitted = (fontSize * scale).coerceAtLeast(9.dp)
            originalStyle.copy(fontSize = fitted.toSp(), lineHeight = (fitted * 1.2f).toSp())
        }
    } else originalStyle
    Layout(
        content = {
            Text(title, modifier = Modifier.clearAndSetSemantics { },
                style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        modifier = Modifier.fillMaxSize()
    ) { children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val label = children.single().measure(Constraints(maxWidth = (height * fraction).roundToInt()))
        layout(width, height) {
            // Center rotated text between the emblem and lower band.
            label.placeWithLayer(
                (width * .49f - label.width / 2f).roundToInt(),
                (height * (if (bound) .622f else .58f) - label.height / 2f).roundToInt()
            ) { rotationZ = 90f }
        }
    }
}
