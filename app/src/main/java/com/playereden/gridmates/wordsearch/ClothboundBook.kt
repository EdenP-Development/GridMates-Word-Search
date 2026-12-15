package com.playereden.gridmates.wordsearch

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
private fun clothImage(path: String): ImageBitmap? {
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

// Map the unlettered binding's luminance to the jacket dye. Preserve its alpha,
// woven grain, rolled edges and the original lighting on the raised bands.
private fun dye(cloth: Color): ColorFilter {
    val r = cloth.red * 2.25f
    val g = cloth.green * 2.25f
    val b = cloth.blue * 2.25f
    return ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        r * .30f, r * .59f, r * .11f, 0f, 0f,
        g * .30f, g * .59f, g * .11f, 0f, 0f,
        b * .30f, b * .59f, b * .11f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )))
}

@Composable
internal fun ClothBinding(theme: WordTheme, blank: ImageBitmap, width: Dp, height: Dp) {
    Box(Modifier.fillMaxSize()) {
        Image(blank, null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds,
            colorFilter = remember(theme) { dye(theme.cloth) })
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val foil = Brush.horizontalGradient(listOf(Color(0xFF815022), Color(0xFFFFE4A1),
                BrassInk, Color(0xFF99551F)))
            for (fraction in listOf(.061f, .084f, .92f, .943f)) {
                val y = size.height * fraction
                val arc = if (fraction < .5f) -.115f else .065f
                val band = Path().apply {
                    moveTo(w * .055f, y)
                    quadraticBezierTo(w * .48f, y + w * arc, w * .93f, y)
                }
                drawPath(band, Color(0x990E0701), style = Stroke(w * .065f))
                drawPath(band, foil, style = Stroke(w * .036f))
            }
        }
        Emblem(theme, Modifier.align(Alignment.TopCenter).padding(top = height * .11f).size(width * .84f))
    }
}
