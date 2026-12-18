package com.playereden.gridmates.wordsearch

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.playereden.gridmates.wordsearch.core.WordTheme

internal fun Modifier.boundJournal(theme: WordTheme) = background(theme.cloth)
    .padding(start = 8.dp, top = 5.dp, end = 6.dp, bottom = 6.dp)
    .background(Color(0xFFB9874F), RoundedCornerShape(8.dp))
    .padding(end = 2.dp, bottom = 3.dp)
    .background(Color(0xFFFFE7B4), RoundedCornerShape(8.dp))
    .padding(end = 2.dp, bottom = 2.dp)
    .background(Brush.horizontalGradient(
        0f to Color(0xFFB58552), .019f to Color(0xFFE7C796),
        .055f to Color(0xFFFFF1D6), .40f to Color(0xFFFFFAE9),
        .94f to Color(0xFFFFF4DB), 1f to Color(0xFFF3D4A0)
    ), RoundedCornerShape(8.dp))
    .drawBehind {
        val x = 9.dp.toPx()
        drawLine(Color(0x55A47439), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        for (i in 0 until (size.height / 12.dp.toPx()).toInt()) {
            val y = (i * 12 + 3).dp.toPx()
            drawLine(Color(0xA6FFF6CE), Offset(x, y), Offset(x, y + 6.dp.toPx()), 1.dp.toPx())
        }
    }

// Keep the cloth and both navigation bars fixed while the new sheet settles.
@Composable
internal fun Modifier.pageTurn(book: String, chapter: Int): Modifier {
    val previous = remember(book) { intArrayOf(-1) }
    val angle = remember(book, chapter) {
        Animatable(when {
            !ValueAnimator.areAnimatorsEnabled() -> 0f
            previous[0] < 0 -> -26f
            chapter < previous[0] -> 15f
            else -> -15f
        })
    }
    LaunchedEffect(angle) {
        previous[0] = chapter
        angle.animateTo(0f, tween(215))
    }
    return graphicsLayer {
        transformOrigin = TransformOrigin(0f, .5f)
        rotationY = angle.value
        cameraDistance = 16f * density
    }
}

@Composable
internal fun JournalRibbon(saved: Boolean) {
    Canvas(Modifier.size(23.dp, 34.dp)) {
        val w = size.width
        val h = size.height
        fun ribbon(d: Float) = Path().apply {
            moveTo(d, d)
            lineTo(w - d, d)
            lineTo(w - d, h - d * 1.6f)
            lineTo(w / 2, h * .76f - d * 1.4f)
            lineTo(d, h - d * 1.6f)
            close()
        }
        drawPath(ribbon(0f), if (saved) Color(0xFF772F1D) else Forest)
        if (saved) {
            drawPath(ribbon(1.8.dp.toPx()), Brush.horizontalGradient(
                listOf(Color(0xFF9E3720), Color(0xFFD96133), Color(0xFF9E3720))))
            drawLine(Color(0xFFFFCD67), Offset(0f, h * .12f), Offset(w, h * .12f), 2.dp.toPx())
            drawCircle(Color(0xFFFFDF93), w * .13f, Offset(w / 2, h * .44f))
        } else drawPath(ribbon(1.8.dp.toPx()), Color(0xFFFFF9E9))
    }
}

@Composable
internal fun JournalSeal(theme: WordTheme, modifier: Modifier = Modifier) {
    Box(modifier.rotate(-7f).background(Color(0xFFFFEDBD), CircleShape)
        .border(2.dp, theme.cloth, CircleShape).padding(5.dp)
        .border(1.dp, theme.cloth, CircleShape).padding(5.dp),
        contentAlignment = Alignment.Center) {
        Emblem(theme, Modifier.fillMaxSize())
    }
}

@Composable
internal fun ChapterTab(theme: WordTheme, number: Int, done: Int, total: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("Chapter $number", color = Color(0xFFFFF6DF),
            modifier = Modifier.background(theme.cloth, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Box(Modifier.weight(1f).height(1.dp).background(Gold.copy(alpha = .5f)))
        Text("$done/$total complete", color = theme.cloth,
            modifier = Modifier.testTag("journal-chapter-count"),
            style = MaterialTheme.typography.labelMedium)
    }
}
