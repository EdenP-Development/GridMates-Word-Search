package com.playereden.gridmates.wordsearch

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.draw.drawBehind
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
internal val WordTheme.cloth: Color get() = when (this) {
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
internal fun Emblem(theme: WordTheme, modifier: Modifier) {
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
        val width = minOf(maxWidth, maxHeight * .73f)
        Hardcover(cloth, Modifier.size(width, width / .73f)
            .testTag("${theme.name.lowercase()}-cloth-cover")) {
            val w = maxWidth
            val h = maxHeight
            val radius = RoundedCornerShape(w * .035f)
            val foil = Brush.linearGradient(listOf(BrassInk, Color(0xFFFFDF8D),
                Color(0xFFB97325), Color(0xFFFFD078)))
            Box(Modifier.matchParentSize().padding(start = w * .124f, end = w * .038f,
                top = w * .04f, bottom = w * .04f).border(w * .012f, foil, radius)
                .padding(w * .024f).border(w * .006f, foil, RoundedCornerShape(w * .035f)))
            Column(Modifier.fillMaxSize().padding(start = w * .149f, end = w * .065f),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(h * .075f))
                Imprint("GridMates", w * .137f, Modifier)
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

// Parallel projection keeps the printed face readable even on the small carousel.
// All layers fit inside the original target, including the rear board and the foot.
@Composable
private fun Hardcover(dye: Color, modifier: Modifier, face: @Composable BoxWithConstraintsScope.() -> Unit) {
    BoxWithConstraints(modifier) {
        val w = maxWidth
        val h = maxHeight
        val curve = RoundedCornerShape(w * .056f, w * .023f, w * .023f, w * .056f)
        Canvas(Modifier.matchParentSize()) {
            val x = size.width
            val y = size.height
            val ink = dye.shade(.32f)
            drawOval(Color(0x55341205), Offset(0f, y * .947f), Size(x, y * .053f))
            drawRoundRect(ink, Offset(x * .071f, y * .045f),
                Size(x * .929f, y * .949f), CornerRadius(x * .027f))
            drawRoundRect(dye.shade(.92f), Offset(x * .075f, y * .05f),
                Size(x * .915f, y * .934f), CornerRadius(x * .022f))
            // Rounded cloth wraps under the bottom of the page block.
            drawPath(Path().apply {
                moveTo(0f, y * .86f)
                lineTo(x * .25f, y * .86f)
                lineTo(x * .25f, y * .99f)
                cubicTo(x * .10f, y, 0f, y * .98f, 0f, y * .91f)
                close()
            }, Brush.horizontalGradient(listOf(ink, dye, ink), 0f, x * .18f))
            val paper = Path().apply {
                moveTo(x * .87f, y * .012f)
                lineTo(x * .974f, y * .067f)
                lineTo(x * .974f, y * .971f)
                lineTo(x * .142f, y * .971f)
                lineTo(x * .067f, y * .907f)
                close()
            }
            clipPath(paper) {
                drawRect(Brush.horizontalGradient(listOf(Color(0xFF95602E), Color(0xFFFFDF9A),
                    Color(0xFFFFF2CC), Color(0xFFCA9656)), x * .90f, x * .982f))
                drawPath(Path().apply {
                    moveTo(0f, y * .89f)
                    lineTo(x * .86f, y * .89f)
                    lineTo(x, y * .988f)
                    lineTo(0f, y)
                    close()
                }, Brush.verticalGradient(listOf(Color(0xFF8A5022), Color(0xFFF8D897),
                    Color(0xFFCA8C45)), y * .93f, y * .98f))
                for (i in 1..4) {
                    val px = x * (.909f + i * .013f)
                    val py = y * (.938f + i * .007f)
                    drawLine(Color(0x55894D21), Offset(px, 0f), Offset(px, py), x * .003f)
                    drawLine(Color(0x55894D21), Offset(0f, py), Offset(px, py), x * .003f)
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth(.918f).fillMaxHeight(.942f)
            .clip(curve).background(Brush.horizontalGradient(
                0f to dye.shade(.43f), .035f to dye.shade(1.55f), .078f to dye,
                .092f to dye.shade(.42f), .105f to dye.shade(1.19f),
                .18f to dye, .84f to dye.shade(.94f), 1f to dye.shade(.72f)))
            .drawBehind {
                val pitch = maxOf(3f, size.width / 79f)
                for (i in 1..(size.height / pitch).toInt()) {
                    val d = i * pitch
                    drawLine(Color(0x0CFFE8BA), Offset(0f, d), Offset(size.width, d), 1f)
                    if (d < size.width) drawLine(Color(0x10250C02), Offset(d, 0f),
                        Offset(d, size.height), 1f)
                }
            }
            .border(w * .009f, dye.shade(.42f), curve), content = face)
    }
}

// The blank and printed editions use the same cloth and foil geometry.
internal val blankCloth = listOf(Color(0xFFB6813E), Color(0xFF994E4D), Color(0xFF416E70))

@Composable
internal fun BlankJacket(finish: Int, width: Dp) {
    val dye = blankCloth[finish]
    val unit = width * .50f
    val gold = Color(0xFFDBB884)
    Hardcover(dye, Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().padding(start = unit * .15f).padding(unit * .075f)
            .border(unit * .026f, gold, RoundedCornerShape(unit * .088f))
            .padding(unit * .055f)
            .border(unit * .012f, gold.copy(alpha = .72f), RoundedCornerShape(unit * .055f)))
        Box(Modifier.align(Alignment.Center).size(unit * .115f)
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
