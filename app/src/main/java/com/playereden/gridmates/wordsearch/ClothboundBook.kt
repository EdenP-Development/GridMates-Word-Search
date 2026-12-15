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

private const val CLEARING = "ws35/cloth/woodland.jpg"
private val BrassInk = Color(0xFFF4BC50)
private val PineCloth = Color(0xFF20442A)

// Availability follows the packaged asset. The public allowlist keeps the existing edition.
@Composable
internal fun hasClothEdition(theme: WordTheme): Boolean {
    if (theme != WordTheme.WOODLAND) return false
    val assets = LocalContext.current.assets
    return remember(assets) {
        try { assets.open(CLEARING).use { true } } catch (_: IOException) { false }
    }
}

@Composable
internal fun rememberClearing(): ImageBitmap? {
    val assets = LocalContext.current.assets
    return remember(assets) {
        try {
            assets.open(CLEARING).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: IOException) { null }
    }
}

@Composable
private fun Owl(modifier: Modifier) {
    Image(painterResource(R.drawable.woodland_owl), null, modifier, contentScale = ContentScale.Fit)
}

@Composable
internal fun WoodlandWindow(scene: ImageBitmap, modifier: Modifier, arched: Boolean) {
    val edge = if (arched) RoundedCornerShape(topStartPercent = 48, topEndPercent = 48,
        bottomStartPercent = 2, bottomEndPercent = 2) else RoundedCornerShape(12.dp)
    Box(modifier.clip(edge).border(2.dp, BrassInk, edge)) {
        Image(scene, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter)
        Owl(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
            .fillMaxHeight(if (arched) .68f else .84f).aspectRatio(1f))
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
internal fun WoodlandJacket(scene: ImageBitmap, modifier: Modifier, onShelf: Boolean) {
    BoxWithConstraints(modifier, contentAlignment = if (onShelf) Alignment.BottomCenter else Alignment.Center) {
        val w = minOf(maxWidth, maxHeight * .70f)
        val h = w / .70f
        val radius = RoundedCornerShape(w * .055f)
        Box(Modifier.size(w, h).testTag("woodland-cloth-cover").clip(radius)
            .background(Brush.horizontalGradient(
                0f to Color(0xFF112917), .035f to Color(0xFF46633C), .07f to Color(0xFF142E1B),
                .1f to PineCloth, .9f to PineCloth, 1f to Color(0xFF112918)))) {
            Box(Modifier.matchParentSize().padding(start = w * .084f, end = w * .038f,
                top = w * .04f, bottom = w * .04f).border(w * .012f, BrassInk, radius)
                .padding(w * .024f).border(w * .005f, BrassInk, RoundedCornerShape(w * .035f)))
            Column(Modifier.fillMaxSize().padding(start = w * .11f, end = w * .065f),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(h * .075f))
                Imprint("GridMates", w * .142f, Modifier)
                Imprint("WORD SEARCH", w * .073f, Modifier)
                Spacer(Modifier.height(h * .035f))
                WoodlandWindow(scene, Modifier.fillMaxWidth().weight(1f), arched = true)
                Imprint("Woodland", w * .124f, Modifier.padding(vertical = h * .023f))
                Spacer(Modifier.height(h * .045f))
            }
        }
    }
}

@Composable
internal fun WoodlandBinding(width: Dp, height: Dp) {
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(width * .09f))
        .background(Brush.horizontalGradient(listOf(
            Color(0xFF102716), Color(0xFF375A33), PineCloth, Color(0xFF0F2516))))) {
        for (y in listOf(.045f, .069f, .925f, .949f)) {
            Spacer(Modifier.offset(y = height * y).fillMaxWidth()
                .height(width * .034f).background(BrassInk))
        }
        Owl(Modifier.align(Alignment.TopCenter).padding(top = height * .103f).size(width * .81f))
    }
}
