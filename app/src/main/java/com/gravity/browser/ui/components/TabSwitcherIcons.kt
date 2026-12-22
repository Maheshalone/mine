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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Overlapping solid + dashed rounded squares icon used for the "(N) inactive item" banner.
 */
@Composable
fun InactiveTabsDashedIcon(
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        val cr = CornerRadius(w * 0.14f, w * 0.14f)

        // Back rounded L-shaped frame (top-left)
        val backPath = Path().apply {
            moveTo(w * 0.30f, h * 0.72f)
            lineTo(w * 0.20f, h * 0.72f)
            quadraticTo(w * 0.12f, h * 0.72f, w * 0.12f, h * 0.64f)
            lineTo(w * 0.12f, h * 0.22f)
            quadraticTo(w * 0.12f, h * 0.14f, w * 0.20f, h * 0.14f)
            lineTo(w * 0.60f, h * 0.14f)
            quadraticTo(w * 0.68f, h * 0.14f, w * 0.68f, h * 0.22f)
            lineTo(w * 0.68f, h * 0.32f)
        }
        drawPath(
            path = backPath,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Front dashed rounded square (bottom-right)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.34f),
            size = Size(w * 0.54f, h * 0.54f),
            cornerRadius = cr,
            style = Stroke(
                width = sw,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.14f, w * 0.09f), 0f),
                cap = StrokeCap.Round
            )
        )
    }
}

/**
 * 2x2 outlined rounded-square grid icon for the Tab Groups switcher segment.
 */
@Composable
fun TabGroupsGridIcon(
    tint: Color,
    size: Dp = 21.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.092f
        val sq = w * 0.32f
        val cr = CornerRadius(w * 0.06f, w * 0.06f)
        val stroke = Stroke(width = sw)

        listOf(
            Offset(w * 0.12f, h * 0.12f),
            Offset(w * 0.56f, h * 0.12f),
            Offset(w * 0.12f, h * 0.56f),
            Offset(w * 0.56f, h * 0.56f)
        ).forEach { topLeft ->
            drawRoundRect(
                color = tint,
                topLeft = topLeft,
                size = Size(sq, sq),
                cornerRadius = cr,
                style = stroke
            )
        }
    }
}

/**
 * Counter-clockwise clock arrow icon used in Tabs segment switcher & History.
 */
@Composable
fun HistoryClockIcon(
    tint: Color,
    size: Dp = 21.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val inset = w * 0.13f
        drawArc(
            color = tint,
            startAngle = -140f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2f, h - inset * 2f),
            style = stroke
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.12f, h * 0.24f)
            lineTo(w * 0.12f, h * 0.44f)
            lineTo(w * 0.31f, h * 0.44f)
        }
        drawPath(arrowHead, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.51f, h * 0.32f),
            end = Offset(w * 0.51f, h * 0.53f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.51f, h * 0.53f),
            end = Offset(w * 0.67f, h * 0.63f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Stylized white monochrome Chrome-like ring icon shown on the active "New tab" card header.
 */
@Composable
fun NewTabRingIcon(
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val outerR = w * 0.44f
        val innerR = w * 0.19f
        drawCircle(color = tint, radius = outerR, center = Offset(cx, cy))
        drawCircle(color = Color(0xFF005F6D), radius = innerR * 1.32f, center = Offset(cx, cy))
        drawCircle(color = tint, radius = innerR * 0.85f, center = Offset(cx, cy))

        // Three subtle tangent divider lines matching the Chrome logo geometry
        val divColor = Color(0xFF005F6D)
        val sw = w * 0.065f
        drawLine(divColor, Offset(cx, cy - innerR * 1.32f), Offset(w * 0.90f, cy - innerR * 1.32f), strokeWidth = sw)
        drawLine(divColor, Offset(cx - innerR * 1.15f, cy + innerR * 0.65f), Offset(w * 0.27f, h * 0.11f), strokeWidth = sw)
        drawLine(divColor, Offset(cx + innerR * 1.15f, cy + innerR * 0.65f), Offset(cx - w * 0.03f, h * 0.96f), strokeWidth = sw)
    }
}

/**
 * Rounded checkbox with checkmark icon for "Select tabs" inside the Tabs 3-dot menu.
 */
@Composable
fun SelectTabsCheckboxIcon(
    tint: Color,
    size: Dp = 21.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val box = Path().apply {
            moveTo(w * 0.86f, h * 0.47f)
            lineTo(w * 0.86f, h * 0.78f)
            quadraticTo(w * 0.86f, h * 0.86f, w * 0.78f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.86f)
            quadraticTo(w * 0.14f, h * 0.86f, w * 0.14f, h * 0.78f)
            lineTo(w * 0.14f, h * 0.22f)
            quadraticTo(w * 0.14f, h * 0.14f, w * 0.22f, h * 0.14f)
            lineTo(w * 0.65f, h * 0.14f)
        }
        drawPath(box, color = tint, style = stroke)
        val check = Path().apply {
            moveTo(w * 0.31f, h * 0.50f)
            lineTo(w * 0.47f, h * 0.66f)
            lineTo(w * 0.88f, h * 0.22f)
        }
        drawPath(check, color = tint, style = stroke)
    }
}

/**
 * Outlined 3-squares + diamond icon for "New tab group".
 */
@Composable
fun TabGroupDiamondIcon(
    tint: Color,
    size: Dp = 21.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val sq = w * 0.31f
        val cr = CornerRadius(w * 0.05f, w * 0.05f)
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.14f), Size(sq, sq), cr, stroke)
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.56f), Size(sq, sq), cr, stroke)
        drawRoundRect(tint, Offset(w * 0.55f, h * 0.56f), Size(sq, sq), cr, stroke)
        rotate(degrees = 45f, pivot = Offset(w * 0.71f, h * 0.29f)) {
            drawRoundRect(
                tint,
                Offset(w * 0.71f - sq * 0.46f, h * 0.29f - sq * 0.46f),
                Size(sq * 0.92f, sq * 0.92f),
                cr,
                stroke
            )
        }
    }
}
