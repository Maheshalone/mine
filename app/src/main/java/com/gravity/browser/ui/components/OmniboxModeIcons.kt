package com.gravity.browser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Exact crisp Chromium vector-drawn icons for the Omnibox overlay,
 * "Add to your search" bottom sheet, Create images chip, and Canvas chip
 * (matching images 2, 3, 4, 5, and 6).
 */

@Composable
fun SparkleSearchIcon(
    tint: Color = Color(0xFF1F1F1F),
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.08f
        // Open magnifying glass ring (gap top-right for the 4-point sparkle)
        val cx = w * 0.43f
        val cy = h * 0.46f
        val r = w * 0.255f
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Handle
        drawLine(
            color = tint,
            start = Offset(cx + r * 0.72f, cy + r * 0.72f),
            end = Offset(w * 0.80f, h * 0.83f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // 4-point AI sparkle star top-right
        val sx = w * 0.72f
        val sy = h * 0.25f
        val sr = w * 0.17f
        val si = sr * 0.28f
        val star = Path().apply {
            moveTo(sx, sy - sr)
            quadraticTo(sx + si, sy - si, sx + sr, sy)
            quadraticTo(sx + si, sy + si, sx, sy + sr)
            quadraticTo(sx - si, sy + si, sx - sr, sy)
            quadraticTo(sx - si, sy - si, sx, sy - sr)
            close()
        }
        drawPath(star, color = tint)
    }
}

@Composable
fun CreateImageIcon(
    tint: Color = Color(0xFF1F1F1F),
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.082f
        // Rounded image frame
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )
        // Swirling banana/brush stroke inside matching images 4 & 5
        val swirl = Path().apply {
            moveTo(w * 0.25f, h * 0.66f)
            cubicTo(w * 0.36f, h * 0.72f, w * 0.56f, h * 0.69f, w * 0.68f, h * 0.48f)
            cubicTo(w * 0.74f, h * 0.37f, w * 0.72f, h * 0.29f, w * 0.63f, h * 0.27f)
        }
        drawPath(
            path = swirl,
            color = tint,
            style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val innerCurve = Path().apply {
            moveTo(w * 0.30f, h * 0.58f)
            cubicTo(w * 0.40f, h * 0.58f, w * 0.54f, h * 0.50f, w * 0.57f, h * 0.34f)
        }
        drawPath(
            path = innerCurve,
            color = tint,
            style = Stroke(width = stroke * 0.95f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CanvasDocIcon(
    tint: Color = Color(0xFF1F1F1F),
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.08f
        // Folded document outline (with space at bottom-left for the 4-point star)
        val doc = Path().apply {
            moveTo(w * 0.24f, h * 0.44f)
            lineTo(w * 0.24f, h * 0.19f)
            quadraticTo(w * 0.24f, h * 0.13f, w * 0.31f, h * 0.13f)
            lineTo(w * 0.58f, h * 0.13f)
            lineTo(w * 0.79f, h * 0.34f)
            lineTo(w * 0.79f, h * 0.80f)
            quadraticTo(w * 0.79f, h * 0.86f, w * 0.72f, h * 0.86f)
            lineTo(w * 0.50f, h * 0.86f)
        }
        drawPath(
            path = doc,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Corner fold
        val fold = Path().apply {
            moveTo(w * 0.58f, h * 0.14f)
            lineTo(w * 0.58f, h * 0.34f)
            lineTo(w * 0.78f, h * 0.34f)
        }
        drawPath(
            path = fold,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // 4-point sparkle star bottom-left
        val sx = w * 0.29f
        val sy = h * 0.69f
        val sr = w * 0.21f
        val si = sr * 0.30f
        val star = Path().apply {
            moveTo(sx, sy - sr)
            quadraticTo(sx + si, sy - si, sx + sr, sy)
            quadraticTo(sx + si, sy + si, sx, sy + sr)
            quadraticTo(sx - si, sy + si, sx - sr, sy)
            quadraticTo(sx - si, sy - si, sx, sy - sr)
            close()
        }
        drawPath(star, color = tint)
    }
}

@Composable
fun GalleryAddIcon(
    tint: Color = Color(0xFF1F1F1F),
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.08f
        // Image frame with top-right opening for +
        val frame = Path().apply {
            moveTo(w * 0.56f, h * 0.19f)
            lineTo(w * 0.20f, h * 0.19f)
            quadraticTo(w * 0.14f, h * 0.19f, w * 0.14f, h * 0.25f)
            lineTo(w * 0.14f, h * 0.79f)
            quadraticTo(w * 0.14f, h * 0.85f, w * 0.20f, h * 0.85f)
            lineTo(w * 0.74f, h * 0.85f)
            quadraticTo(w * 0.80f, h * 0.85f, w * 0.80f, h * 0.79f)
            lineTo(w * 0.80f, h * 0.43f)
        }
        drawPath(
            path = frame,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Mountains silhouette
        val mtn = Path().apply {
            moveTo(w * 0.22f, h * 0.74f)
            lineTo(w * 0.37f, h * 0.55f)
            lineTo(w * 0.49f, h * 0.69f)
            lineTo(w * 0.61f, h * 0.52f)
            lineTo(w * 0.73f, h * 0.74f)
            close()
        }
        drawPath(mtn, color = tint)
        // Plus badge top-right
        val px = w * 0.78f
        val py = h * 0.22f
        val pr = w * 0.14f
        drawLine(tint, Offset(px - pr, py), Offset(px + pr, py), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(px, py - pr), Offset(px, py + pr), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun TabsGridIcon(
    tint: Color = Color(0xFF1F1F1F),
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val box = w * 0.29f
        val gap = w * 0.10f
        val left = (w - (box * 2 + gap)) / 2f
        val top = (h - (box * 2 + gap)) / 2f
        val cr = CornerRadius(w * 0.05f, w * 0.05f)
        val positions = listOf(
            Offset(left, top),
            Offset(left + box + gap, top),
            Offset(left, top + box + gap),
            Offset(left + box + gap, top + box + gap)
        )
        positions.forEach { pos ->
            drawRoundRect(
                color = tint,
                topLeft = pos,
                size = Size(box, box),
                cornerRadius = cr,
                style = Stroke(width = stroke, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun FillUpLeftArrowIcon(
    tint: Color = Color(0xFF1F1F1F),
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        // Shaft bottom-right to top-left
        drawLine(
            color = tint,
            start = Offset(w * 0.74f, h * 0.74f),
            end = Offset(w * 0.27f, h * 0.27f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Arrow head
        val head = Path().apply {
            moveTo(w * 0.27f, h * 0.62f)
            lineTo(w * 0.27f, h * 0.27f)
            lineTo(w * 0.62f, h * 0.27f)
        }
        drawPath(
            path = head,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
