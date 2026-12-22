package com.gravity.browser.toolbar

import android.graphics.drawable.Drawable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gravity.browser.omnibox.LocationBarBackgroundDrawable
import kotlin.math.roundToInt

/** Maps the toolbar enum to `LocationBarBackgroundDrawable.HairlineBehavior` IntDef. */
@LocationBarBackgroundDrawable.HairlineBehavior
fun HairlineBehavior.toDrawableBehavior(): Int = when (this) {
    HairlineBehavior.NONE -> LocationBarBackgroundDrawable.HairlineBehavior.NONE
    HairlineBehavior.RAINBOW -> LocationBarBackgroundDrawable.HairlineBehavior.RAINBOW
    HairlineBehavior.SOLID -> LocationBarBackgroundDrawable.HairlineBehavior.SOLID
}

/**
 * Compose modifier backed by the real Chromium `LocationBarBackgroundDrawable` renderer.
 *
 * When [hairlineBehavior] is [HairlineBehavior.RAINBOW], runs Chromium's GLiF sweep-gradient
 * rotation (300° -> 450°) and `BlurMaskFilter` keyframe pulse clipped to `mOuterPath` so the
 * blurred inner glow never bleeds outside the pill border.
 * When [hairlineBehavior] is [HairlineBehavior.SOLID], draws the inset standby border in
 * [standbyColor].
 */
fun Modifier.locationBarHairline(
    hairlineBehavior: HairlineBehavior,
    cornerRadius: Dp,
    strokeWidth: Dp = 1.6.dp,
    blurStrokeWidth: Dp = 6.dp,
    standbyColor: Color = Color.Transparent
): Modifier = composed {
    if (hairlineBehavior == HairlineBehavior.NONE) {
        return@composed this
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }
    val blurPx = with(density) { blurStrokeWidth.toPx() }
    val cornerPx = with(density) { cornerRadius.toPx() }
    val standbyArgb = standbyColor.toArgb()
    val drawableBehavior = hairlineBehavior.toDrawableBehavior()

    val drawable = remember(context, strokePx, blurPx) {
        LocationBarBackgroundDrawable(
            context = context,
            cornerRadiusPx = cornerPx,
            strokePx = strokePx,
            blurStrokePx = blurPx
        ).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }

    var drawTick by remember(drawable) { mutableIntStateOf(0) }

    DisposableEffect(drawable) {
        val callback = object : Drawable.Callback {
            override fun invalidateDrawable(who: Drawable) {
                drawTick++
            }

            override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) = Unit
            override fun unscheduleDrawable(who: Drawable, what: Runnable) = Unit
        }
        drawable.callback = callback
        onDispose {
            drawable.cancelAnimations()
            drawable.callback = null
        }
    }

    SideEffect {
        drawable.setCornerRadius(cornerPx)
        drawable.setStandbyColor(standbyArgb)
        drawable.setHairlineBehavior(drawableBehavior)
    }

    drawWithContent {
        drawContent()
        // Read drawTick so ObjectAnimator invalidations trigger smooth Compose redraws.
        val unusedTick = drawTick
        if (unusedTick >= 0) {
            val w = size.width.roundToInt().coerceAtLeast(0)
            val h = size.height.roundToInt().coerceAtLeast(0)
            if (w > 0 && h > 0) {
                val b = drawable.bounds
                if (b.left != 0 || b.top != 0 || b.right != w || b.bottom != h) {
                    drawable.setBounds(0, 0, w, h)
                }
                drawIntoCanvas { canvas ->
                    drawable.draw(canvas.nativeCanvas)
                }
            }
        }
    }
}

/**
 * Full background + hairline modifier backed directly by Chromium's `LocationBarBackgroundDrawable`
 * (fills the rounded background via `GradientDrawable` and overlays the active hairline mode).
 */
fun Modifier.locationBarBackground(
    backgroundColor: Color,
    cornerRadius: Dp,
    hairlineBehavior: HairlineBehavior = HairlineBehavior.NONE,
    standbyColor: Color = Color.Transparent,
    strokeWidth: Dp = 1.0.dp,
    blurStrokeWidth: Dp = 6.dp
): Modifier = composed {
    val context = LocalContext.current
    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }
    val blurPx = with(density) { blurStrokeWidth.toPx() }
    val cornerPx = with(density) { cornerRadius.toPx() }
    val bgArgb = backgroundColor.toArgb()
    val standbyArgb = standbyColor.toArgb()
    val drawableBehavior = hairlineBehavior.toDrawableBehavior()

    val drawable = remember(context, strokePx, blurPx) {
        LocationBarBackgroundDrawable(
            context = context,
            cornerRadiusPx = cornerPx,
            strokePx = strokePx,
            blurStrokePx = blurPx
        )
    }

    var drawTick by remember(drawable) { mutableIntStateOf(0) }

    DisposableEffect(drawable) {
        val callback = object : Drawable.Callback {
            override fun invalidateDrawable(who: Drawable) {
                drawTick++
            }

            override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) = Unit
            override fun unscheduleDrawable(who: Drawable, what: Runnable) = Unit
        }
        drawable.callback = callback
        onDispose {
            drawable.cancelAnimations()
            drawable.callback = null
        }
    }

    SideEffect {
        drawable.setBackgroundColor(bgArgb)
        drawable.setCornerRadius(cornerPx)
        drawable.setStandbyColor(standbyArgb)
        drawable.setHairlineBehavior(drawableBehavior)
    }

    drawBehind {
        val unusedTick = drawTick
        if (unusedTick >= 0) {
            val w = size.width.roundToInt().coerceAtLeast(0)
            val h = size.height.roundToInt().coerceAtLeast(0)
            if (w > 0 && h > 0) {
                val b = drawable.bounds
                if (b.left != 0 || b.top != 0 || b.right != w || b.bottom != h) {
                    drawable.setBounds(0, 0, w, h)
                }
                drawIntoCanvas { canvas ->
                    drawable.draw(canvas.nativeCanvas)
                }
            }
        }
    }
}
