package com.playereden.gridmates.wordsearch

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.WordTheme
import java.io.IOException

private val BrassInk = Color(0xFFF4BC50)
private val WordTheme.cloth: Color get() = when (this) {
    WordTheme.WOODLAND -> Color(0xFF205235)
    WordTheme.GARDEN -> Color(0xFF9C391B)
    WordTheme.SPACE -> Color(0xFF29356B)
}

private val WordTheme.artPath get() = "ws35/cloth/" + name.lowercase()

@Composable
internal fun hasClothEdition(theme: WordTheme): Boolean {
    val assets = LocalContext.current.assets
    val files = remember(assets) {
        try { assets.list("ws35/cloth")?.toSet().orEmpty() } catch (_: IOException) { emptySet() }
    }
    val key = theme.name.lowercase()
    return "$key.jpg" in files && (theme == WordTheme.WOODLAND || "$key.png" in files)
}

@Composable
internal fun clothImage(path: String): ImageBitmap? {
    val assets = LocalContext.current.assets
    return remember(assets, path) {
        try {
            assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: IOException) { null }
    }
}

@Composable
internal fun rememberBookScene(theme: WordTheme) = clothImage(theme.artPath + ".jpg")

@Composable
private fun Emblem(theme: WordTheme, modifier: Modifier) {
    if (theme == WordTheme.WOODLAND) {
        Image(painterResource(R.drawable.woodland_owl), null, modifier, contentScale = ContentScale.Fit)
    } else {
        clothImage(theme.artPath + ".png")?.let {
            Image(it, null, modifier, contentScale = ContentScale.Fit)
        }
    }
}

@Composable
internal fun BookWindow(theme: WordTheme, scene: ImageBitmap, modifier: Modifier, arched: Boolean) {
    val edge = if (arched) RoundedCornerShape(topStartPercent = 48, topEndPercent = 48,
        bottomStartPercent = 2, bottomEndPercent = 2) else RoundedCornerShape(12.dp)
    Box(modifier.clip(edge).border(2.dp, BrassInk, edge)) {
        Image(scene, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter)
        Emblem(theme, Modifier.align(if (theme == WordTheme.SPACE) Alignment.Center else Alignment.BottomCenter).padding(bottom = 4.dp)
            .fillMaxHeight(if (arched) .68f else .72f).aspectRatio(1f))
    }
}

// The printed jacket is artwork. Outside it, native controls expose the live title and action.
@Composable
private fun Imprint(label: String, size: Dp, modifier: Modifier) {
    val density = LocalDensity.current
    Text(label, modifier.clearAndSetSemantics { }, color = Color(0xFFFFEAC0),
        fontFamily = GridMatesStoryTypeface, fontWeight = FontWeight.Bold,
        fontSize = with(density) { size.toSp() }, lineHeight = with(density) { (size * 1.1f).toSp() },
        maxLines = 1, softWrap = false)
}

@Composable
internal fun ClothJacket(theme: WordTheme, scene: ImageBitmap, modifier: Modifier, onShelf: Boolean) {
    BoxWithConstraints(modifier, contentAlignment = if (onShelf) Alignment.BottomCenter else Alignment.Center) {
        val cloth = theme.cloth
        val w = minOf(maxWidth, maxHeight * .70f)
        val h = w / .70f
        val radius = RoundedCornerShape(w * .055f)
        Box(Modifier.size(w, h).testTag("${theme.name.lowercase()}-cloth-cover").clip(radius)
            .background(Brush.horizontalGradient(
                0f to cloth.shade(.43f), .035f to cloth.shade(1.4f), .07f to cloth.shade(.52f),
                .11f to cloth, .85f to cloth, 1f to cloth.shade(.64f)))) {
            Box(Modifier.matchParentSize().padding(start = w * .084f, end = w * .038f,
                top = w * .04f, bottom = w * .04f).border(w * .012f, BrassInk, radius)
                .padding(w * .024f).border(w * .005f, BrassInk, RoundedCornerShape(w * .035f)))
            Column(Modifier.fillMaxSize().padding(start = w * .11f, end = w * .065f),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(h * .075f))
                Imprint("GridMates", w * .148f, Modifier)
                Imprint("WORD SEARCH", w * .073f, Modifier)
                Spacer(Modifier.height(h * .035f))
                BookWindow(theme, scene, Modifier.fillMaxWidth().weight(1f), arched = true)
                Imprint(theme.name.lowercase().replaceFirstChar { it.uppercase() }, w * .124f, Modifier.padding(vertical = h * .023f))
                Spacer(Modifier.height(h * .045f))
            }
        }
    }
}

private fun Color.shade(k: Float) = Color(
    (red * k).coerceAtMost(1f), (green * k).coerceAtMost(1f), (blue * k).coerceAtMost(1f)
)

// The blank and printed editions use the same cloth and foil geometry.
internal val blankCloth = listOf(Color(0xFF947144), Color(0xFF985849), Color(0xFF526971))

@Composable
internal fun IllustratedBinding(theme: WordTheme?, finish: Int, width: Dp, height: Dp, cover: Boolean = false) {
    val dye = theme?.cloth ?: blankCloth[finish]
    val unit = if (cover) width * .50f else width
    val gold = if (theme == null) Color(0xFFDBB884) else BrassInk
    val curve = RoundedCornerShape(unit * .125f)
    Box(Modifier.fillMaxSize().clip(curve).background(Brush.horizontalGradient(
        0f to dye.shade(.48f), .055f to dye.shade(1.38f), .15f to dye.shade(1.07f),
        .77f to dye, .96f to dye.shade(.76f), 1f to dye.shade(.40f)
    )).border(unit * .022f, dye.shade(.54f), curve)) {
        Box(Modifier.matchParentSize().padding(unit * .075f)
            .border(unit * .026f, gold, RoundedCornerShape(unit * .088f))
            .padding(unit * .055f)
            .border(unit * .012f, gold.copy(alpha = .72f), RoundedCornerShape(unit * .055f)))
        if (theme != null) {
            rememberBookScene(theme)?.let { scene ->
                Box(Modifier.align(Alignment.TopCenter).padding(top = unit * .21f)
                    .size(width * .72f, minOf(height * .25f, width * .91f))) {
                    BookWindow(theme, scene, Modifier.fillMaxSize(), arched = true)
                }
            }
        }
        // A small stamped lozenge, subdued on unprinted stock.
        Box(Modifier.align(if (cover) Alignment.Center else Alignment.BottomCenter)
            .padding(bottom = if (cover) 0.dp else unit * .26f).size(unit * .115f)
            .rotate(45f).background(gold, RoundedCornerShape(unit * .022f)))
    }
}

// Shared 42dp shelf footprint keeps the book baseline and page rail stable.
@Composable
internal fun IllustratedLedge(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(42.dp)) {
        val dark = Color(0xFF643015)
        val edge = RoundedCornerShape(5.dp)
        Box(Modifier.fillMaxWidth().height(38.dp).background(Brush.verticalGradient(
            listOf(Color(0xAA431708), Color.Transparent))))
        for (side in listOf(Alignment.TopStart, Alignment.TopEnd)) {
            Box(Modifier.align(side).padding(horizontal = 14.dp).size(16.dp, 31.dp)
                .background(Color(0xFFA44718), edge).border(1.5.dp, dark, edge))
        }
        Box(Modifier.fillMaxWidth().height(20.dp).background(Brush.verticalGradient(
            0f to Color(0xFFE79740), .22f to Color(0xFFFFBC62),
            .28f to Color(0xFFB15219), .38f to Color(0xFFE6802D),
            .82f to Color(0xFFC55A1A), 1f to dark
        ), edge).border(1.5.dp, dark, edge))
        Box(Modifier.align(Alignment.TopCenter).padding(top = 9.dp).size(6.dp)
            .rotate(45f).background(BrassInk, RoundedCornerShape(1.dp)))
    }
}
