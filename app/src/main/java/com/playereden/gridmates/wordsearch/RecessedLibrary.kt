package com.playereden.gridmates.wordsearch

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

/** The inside faces of the posts are at 10% and 90% of the daisy master. */
@Composable
internal fun CabinetInterior(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val ink = Color(0xFF401908)
        drawRect(Brush.horizontalGradient(
            0f to ink.copy(alpha = .78f), .035f to ink.copy(alpha = .53f),
            .13f to ink.copy(alpha = .23f), .65f to ink.copy(alpha = .14f),
            .92f to ink.copy(alpha = .30f), 1f to ink.copy(alpha = .72f)
        ))
        drawRect(Brush.verticalGradient(
            0f to ink.copy(alpha = .65f), .12f to Color.Transparent,
            .89f to Color.Transparent, 1f to ink.copy(alpha = .52f)
        ))
        val inset = minOf(w * .045f, 15.dp.toPx())
        for (x in listOf(0f, w)) {
            val back = if (x == 0f) inset else w - inset
            drawPath(Path().apply {
                moveTo(x, 0f)
                lineTo(back, inset)
                lineTo(back, h - inset)
                lineTo(x, h)
                close()
            }, if (x == 0f) Color(0x3BD57528) else Color(0x451F0903))
            drawLine(ink.copy(alpha = .6f), Offset(back, inset), Offset(back, h - inset), 1.dp.toPx())
        }
    }
}

/** The top plane extends behind the book feet. The lip begins in front of them. */
@Composable
internal fun RecessedShelf(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val depth = 16.dp.toPx()
        val lip = 15.dp.toPx()
        val edge = minOf(w * .045f, 15.dp.toPx())
        val ink = Color(0xFF4E200B)
        drawRect(Brush.verticalGradient(
            listOf(Color(0xCD301005), Color.Transparent), depth + lip, size.height
        ), Offset(0f, depth + lip), Size(w, size.height - depth - lip))
        val top = Path().apply {
            moveTo(edge, 0f)
            lineTo(w - edge, 0f)
            lineTo(w, depth)
            lineTo(0f, depth)
            close()
        }
        drawPath(top, Brush.verticalGradient(
            listOf(Color(0xFF61270C), Color(0xFFB55A1C), Color(0xFFF2A44B)), 0f, depth
        ))
        drawRoundRect(Brush.verticalGradient(
            0f to Color(0xFFFFCA73), .12f to Color(0xFFF5A548),
            .23f to Color(0xFFBE5A19), .6f to Color(0xFFA94812),
            .78f to Color(0xFF853308), .86f to Color(0xFFCB6720), 1f to ink,
            startY = depth, endY = depth + lip
        ), Offset(0f, depth), Size(w, lip), CornerRadius(1.dp.toPx()))
        drawRect(Brush.horizontalGradient(
            0f to Color(0xAE391506), .08f to Color.Transparent,
            .85f to Color.Transparent, 1f to Color(0xAD391506)
        ), size = Size(w, depth + lip))
        drawLine(ink, Offset(0f, depth + lip), Offset(w, depth + lip), 1.dp.toPx())
    }
}
