package com.gravity.browser.omnibox

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.TypedValue

/**
 * Native Android [Drawable] matching Chromium's `SiteSearchChipDrawable`.
 *
 * Displayed as a relative compound drawable inside [AutocompleteEditText] when a site search
 * keyword chip (e.g. `@youtube `) is active, with automatic incognito color switching and
 * width clamping inside `onSizeChanged`.
 */
class SiteSearchChipDrawable(
    context: Context,
    keyword: String,
    incognitoColorsEnabled: Boolean
) : Drawable() {

    private val density = context.resources.displayMetrics.density
    private val displayText = "Search $keyword"

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            13.5f,
            context.resources.displayMetrics
        )
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    private val horizontalPaddingPx = 10f * density
    private val verticalHeightPx = 30f * density
    private val trailingGapPx = 6f * density
    private val pillRect = RectF()
    private val textPaintCopy = Paint(textPaint)

    init {
        setIncognitoColorsEnabled(context, incognitoColorsEnabled)
    }

    fun setIncognitoColorsEnabled(context: Context, enabled: Boolean) {
        if (enabled) {
            bgPaint.color = Color.parseColor("#353940")
            strokePaint.color = Color.parseColor("#545963")
            textPaint.color = Color.parseColor("#E8EAED")
        } else {
            bgPaint.color = Color.parseColor("#E2E8F0")
            strokePaint.color = Color.parseColor("#CBD5E1")
            textPaint.color = Color.parseColor("#1F1F1F")
        }
        invalidateSelf()
    }

    override fun getIntrinsicWidth(): Int {
        val textWidth = textPaint.measureText(displayText)
        return (textWidth + horizontalPaddingPx * 2f + trailingGapPx).toInt()
    }

    override fun getIntrinsicHeight(): Int = verticalHeightPx.toInt()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return

        val pillRight = (b.right - trailingGapPx).coerceAtLeast(b.left + 1f)
        pillRect.set(
            b.left.toFloat(),
            b.top + 1f * density,
            pillRight,
            b.bottom - 1f * density
        )
        val radius = pillRect.height() / 2f
        canvas.drawRoundRect(pillRect, radius, radius, bgPaint)
        canvas.drawRoundRect(pillRect, radius, radius, strokePaint)

        val maxTextWidth = (pillRect.width() - horizontalPaddingPx * 2f).coerceAtLeast(0f)
        textPaintCopy.set(textPaint)
        val ellipsized = TextUtils.ellipsize(
            displayText,
            android.text.TextPaint(textPaintCopy),
            maxTextWidth,
            TextUtils.TruncateAt.END
        ).toString()

        val fm = textPaint.fontMetrics
        val baseline = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(
            ellipsized,
            pillRect.left + horizontalPaddingPx,
            baseline,
            textPaint
        )
    }

    override fun setAlpha(alpha: Int) {
        bgPaint.alpha = alpha
        strokePaint.alpha = alpha
        textPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        bgPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
        textPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Android API", ReplaceWith("PixelFormat.TRANSLUCENT"))
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
