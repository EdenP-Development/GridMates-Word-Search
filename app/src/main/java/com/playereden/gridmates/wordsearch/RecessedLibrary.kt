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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

/** The inside faces of the posts are at 10% and 90% of the daisy master. */
@Composable
internal fun CabinetInterior(modifier: Modifier) {
    Canvas(modifier) {
        clipPath(daisyOpening()) { drawRecess() }
    }
}

// Trace the foliage where it crosses the posts in the 887 x 1774 daisy illustration.
// Coordinates are relative to the padded opening (x 89..798, y 98..1723).
private fun DrawScope.daisyOpening(): Path {
    val x = size.width / 709f
    val y = size.height / 1625f
    return Path().apply {
        moveTo(0f, 107 * y)
        cubicTo(30 * x, 113 * y, 33 * x, 74 * y, 8 * x, 52 * y)
        cubicTo(53 * x, 67 * y, 51 * x, 32 * y, 48 * x, 25 * y)
        cubicTo(82 * x, 43 * y, 96 * x, 11 * y, 74 * x, 0f)
        lineTo(623 * x, 0f)
        cubicTo(603 * x, 19 * y, 628 * x, 41 * y, 650 * x, 26 * y)
        cubicTo(638 * x, 53 * y, 672 * x, 64 * y, 693 * x, 51 * y)
        cubicTo(669 * x, 79 * y, 671 * x, 119 * y, 709 * x, 102 * y)
        lineTo(size.width, 1459 * y)
        cubicTo(672 * x, 1428 * y, 650 * x, 1465 * y, 672 * x, 1474 * y)
        cubicTo(642 * x, 1469 * y, 638 * x, 1497 * y, 680 * x, 1513 * y)
        lineTo(683 * x, 1527 * y)
        cubicTo(650 * x, 1500 * y, 589 * x, 1520 * y, 654 * x, 1564 * y)
        cubicTo(618 * x, 1581 * y, 602 * x, 1623 * y, 633 * x, 1625 * y)
        lineTo(80 * x, size.height)
        cubicTo(110 * x, 1622 * y, 79 * x, 1573 * y, 48 * x, 1564 * y)
        cubicTo(109 * x, 1516 * y, 63 * x, 1498 * y, 26 * x, 1524 * y)
        lineTo(31 * x, 1513 * y)
        cubicTo(69 * x, 1496 * y, 63 * x, 1461 * y, 37 * x, 1470 * y)
        cubicTo(57 * x, 1440 * y, 16 * x, 1428 * y, 0f, 1460 * y)
        close()
    }
}

private fun DrawScope.drawRecess() {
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

/** The top plane extends behind the book feet. The lip begins in front of them. */
@Composable
internal fun RecessedShelf(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val depth = 16.dp.toPx()
        val lip = 18.dp.toPx()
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
        // Tapered grain on the front board, below the bright bevel.
        for (i in 0..3) {
            val start = w * (i * .23f - .02f)
            val mid = depth + lip * (if (i % 2 == 0) .41f else .61f)
            drawPath(Path().apply {
                moveTo(maxOf(0f, start), mid)
                cubicTo(start + w * .09f, mid - lip * .16f, start + w * .18f, mid + lip * .13f,
                    start + w * .30f, mid)
                quadraticTo(start + w * .17f, mid + lip * .15f, maxOf(0f, start), mid)
                close()
            }, if (i % 2 == 0) Color(0x3390390D) else Color(0x29FFBC68))
        }
        drawRect(Brush.horizontalGradient(
            0f to Color(0xAE391506), .08f to Color.Transparent,
            .85f to Color.Transparent, 1f to Color(0xAD391506)
        ), size = Size(w, depth + lip))
        drawLine(ink, Offset(0f, depth + lip), Offset(w, depth + lip), 1.dp.toPx())
    }
}
