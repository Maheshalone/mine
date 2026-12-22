package com.gravity.browser.omnibox

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.os.LocaleList
import android.text.Editable
import android.text.InputType
import android.text.Selection
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.text.style.ReplacementSpan
import android.util.AttributeSet
import android.util.SparseIntArray
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.view.textclassifier.TextClassifier
import android.widget.TextView
import androidx.annotation.IntDef
import androidx.annotation.Px
import androidx.core.view.inputmethod.EditorInfoCompat
import kotlin.math.ceil
import kotlin.math.min

/**
 * Constants and limits ported from Chromium's `org.chromium.chrome.browser.omnibox.UrlBar`.
 */
object UrlBarConstants {
    const val MAX_DISPLAYABLE_LENGTH = 4000
    const val MAX_DISPLAYABLE_LENGTH_LOW_END = 1000
    const val MIN_LENGTH_FOR_TRUNCATION = 100
    const val MAX_URL_LENGTH_FOR_MEASUREMENT = 150
    const val MAX_REPORTED_TEXT_WIDTH_PX = 1_000_000
    const val MULTILINE_EDIT_MAX_LINES = 5
    const val DESKTOP_MULTILINE_EDIT_MAX_LINES = 8
    const val IME_OPTION_RESTRICT_STYLUS_WRITING_AREA = "restrictDirectWritingArea=true"
    const val FONT_FEATURE_SETTINGS_NO_LIGATURES = "liga=0, clig=0, calt=0, dlig=0"
    const val ELLIPSIS = "\u2026"
}

/** What scrolling action should be taken after the URL bar text changes (`UrlBar.ScrollType`). */
@IntDef(
    UrlBarScrollType.NO_SCROLL,
    UrlBarScrollType.SCROLL_TO_TLD,
    UrlBarScrollType.SCROLL_TO_BEGINNING
)
@Retention(AnnotationRetention.SOURCE)
annotation class UrlBarScrollTypeDef

object UrlBarScrollType {
    const val NO_SCROLL = 0
    const val SCROLL_TO_TLD = 1
    const val SCROLL_TO_BEGINNING = 2
}

/** Resolved direction and alignment matching `UrlBar.fixupTextDirection()`. */
data class UrlBarTextDirectionSpec(
    val textDirection: Int,
    val textAlignment: Int
)

/** Ellipsis span range computed by `UrlBar.limitDisplayableLength()`. */
data class UrlBarEllipsisSpanRange(
    val start: Int,
    val end: Int
)

/**
 * Pure Kotlin port of Chromium's `UrlBar.java` rules so all edge cases are unit-testable.
 */
object UrlBarRules {

    /**
     * Port of `UrlBar.getOriginEndIndexWithoutPort()`.
     * Trims a trailing `:port` suffix while refusing to strip `http://:8080` or `scheme:`.
     */
    fun getOriginEndIndexWithoutPort(text: CharSequence, originEndIndex: Int): Int {
        if (originEndIndex <= 0) return 0
        val clamped = originEndIndex.coerceAtMost(text.length)
        var index = clamped
        while (index > 0 && text[index - 1] in '0'..'9') {
            index--
        }
        if (index < clamped &&
            index > 1 &&
            text[index - 1] == ':' &&
            text[index - 2] != '/' &&
            text[index - 2] != ':'
        ) {
            return index - 1
        }
        return clamped
    }

    /**
     * Computes a safe measurement prefix length capped at [maxLength] without splitting a
     * UTF-16 surrogate pair (`UrlBar.getTextWidth()`).
     */
    fun computeSafeMeasurementLength(text: CharSequence, maxLength: Int = UrlBarConstants.MAX_URL_LENGTH_FOR_MEASUREMENT): Int {
        val total = text.length
        var len = min(total, maxLength.coerceAtLeast(0))
        if (len in 1 until total && Character.isHighSurrogate(text[len - 1])) {
            len--
        }
        return len
    }

    /**
     * Port of `UrlBar.fixupTextDirection()`.
     */
    fun resolveTextDirectionMode(
        textLength: Int,
        isFocused: Boolean,
        useNaturalTextDirection: Boolean
    ): UrlBarTextDirectionSpec = when {
        textLength == 0 -> UrlBarTextDirectionSpec(
            textDirection = View.TEXT_DIRECTION_INHERIT,
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        )
        isFocused || useNaturalTextDirection -> UrlBarTextDirectionSpec(
            textDirection = View.TEXT_DIRECTION_INHERIT,
            textAlignment = View.TEXT_ALIGNMENT_TEXT_START
        )
        else -> UrlBarTextDirectionSpec(
            textDirection = View.TEXT_DIRECTION_LTR,
            textAlignment = View.TEXT_ALIGNMENT_TEXT_START
        )
    }

    /**
     * Port of `UrlBar.setEllipsize()` safety rule: only `END` or `null` is allowed so start/middle
     * truncation or marquee scrolling can never hide the displayed origin.
     */
    fun sanitizeEllipsizeMode(where: TextUtils.TruncateAt?): TextUtils.TruncateAt? =
        if (where == null || where == TextUtils.TruncateAt.END) where else TextUtils.TruncateAt.END

    /**
     * Port of `UrlBar.limitDisplayableLength()` range calculation.
     */
    fun computeDisplayableEllipsisRange(
        text: CharSequence,
        originEndIndex: Int,
        boundsSpanStart: Int,
        maxLength: Int,
        isFocused: Boolean,
        boundsEllipsisEnabled: Boolean
    ): UrlBarEllipsisSpanRange? {
        val textLength = text.length
        val validBoundsStart = if (textLength > maxLength && boundsSpanStart in 0 until textLength) {
            boundsSpanStart
        } else {
            -1
        }
        val visibleLength = if (validBoundsStart >= 0) validBoundsStart else textLength
        if (visibleLength <= maxLength) return null

        val safeOriginEnd = getOriginEndIndexWithoutPort(text, min(originEndIndex, textLength))
        return if (boundsEllipsisEnabled && !isFocused && validBoundsStart < 0 && safeOriginEnd <= maxLength) {
            UrlBarEllipsisSpanRange(start = maxLength, end = textLength)
        } else {
            val spanLeft = maxLength / 2
            UrlBarEllipsisSpanRange(start = spanLeft, end = visibleLength - spanLeft)
        }
    }

    /** Port of `UrlBar.getLeftFadingEdgeStrength()`. */
    fun computeLeftFadingEdgeStrength(scrollX: Int): Float = if (scrollX > 0) 1f else 0f

    /** Port of `UrlBar.getRightFadingEdgeStrength()`. */
    fun computeRightFadingEdgeStrength(): Float = 0f

    /** Sanitizes text for Paste / Paste-and-Go actions. */
    fun sanitizeClipboardText(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = OmniboxViewUtil.sanitizeTextForPaste(raw)
        return cleaned.ifEmpty { null }
    }
}

/**
 * Native Kotlin port of Chromium's `org.chromium.chrome.browser.omnibox.UrlBar`.
 *
 * Extends [AutocompleteEditText] with:
 * - Deceptive ligature disabling (`liga=0, clig=0, calt=0, dlig=0`)
 * - Padding-bounded canvas clipping against glitch/Zalgo text overflow
 * - Origin-preserving `TruncateAt.END`-only ellipsize guard
 * - Natural text IME switching (`TYPE_TEXT_FLAG_AUTO_CORRECT | TYPE_TEXT_FLAG_CAP_SENTENCES` vs
 *   `TYPE_TEXT_VARIATION_URI`) for AI Mode vs URL entry
 * - Stylus handwriting restriction (`restrictDirectWritingArea=true`)
 * - Cached `getTextWidth()` bounded to 150 chars with surrogate-pair safety
 * - `EllipsisSpan` / `BoundsEllipsisSpan` displayable length capping (`4000` / `1000` chars)
 * - Sanitized clipboard Paste handling & `onPerformPasteAndGo` hook
 */
open class UrlBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.editTextStyle
) : AutocompleteEditText(context, attrs, defStyleAttr) {

    private val clipBounds = Rect()
    private var defaultHandwritingBoundsOffsetVertical = 0f
    private var focusedState = false
    private var desiredCursorVisible = true
    private var allowMultilineInput = false
    private var useNaturalTextDirection = false
    private var useNaturalTextIme = false
    private var boundsEllipsisEnabled = false
    private var didEllipsizeTextHint = false
    private var originEndIndex = 0

    // Cached getTextWidth() state (zero allocations on repeated measure passes)
    private var lastMeasuredText: String? = null
    private var lastMeasuredTextSize = 0f
    private var lastMeasuredTextLength = 0
    private var lastMeasuredTextWidth = -1

    /** Optional hook invoked when user chooses Paste and Go. */
    var onPerformPasteAndGo: ((String) -> Unit)? = null

    /** Optional hook to override clipboard learning permission (false in Incognito). */
    var allowKeyboardLearning: Boolean = true

    init {
        isHorizontalFadingEdgeEnabled = true
        isVerticalScrollBarEnabled = false
        isElegantTextHeight = true
        fontFeatureSettings = UrlBarConstants.FONT_FEATURE_SETTINGS_NO_LIGATURES
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        privateImeOptions = UrlBarConstants.IME_OPTION_RESTRICT_STYLUS_WRITING_AREA

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setTextClassifier(TextClassifier.NO_OP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            setIsHandwritingDelegate(true)
            defaultHandwritingBoundsOffsetVertical = handwritingBoundsOffsetBottom
            setHandwritingBoundsOffsets(
                handwritingBoundsOffsetLeft,
                0f,
                handwritingBoundsOffsetRight,
                handwritingBoundsOffsetBottom
            )
        }
    }

    /** Controls whether stylus handwriting extends below the URL bar. */
    fun setHandwritingBoundsExtendBelow(extend: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        setHandwritingBoundsOffsets(
            handwritingBoundsOffsetLeft,
            handwritingBoundsOffsetTop,
            handwritingBoundsOffsetRight,
            if (extend) defaultHandwritingBoundsOffsetVertical else 0f
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.save()
        clipBounds.set(
            scrollX,
            paddingTop + scrollY,
            scrollX + width,
            height + scrollY - paddingBottom
        )
        canvas.clipRect(clipBounds)
        super.onDraw(canvas)
        canvas.restore()
    }

    override fun setEllipsize(where: TextUtils.TruncateAt?) {
        super.setEllipsize(UrlBarRules.sanitizeEllipsizeMode(where))
    }

    fun setBoundsEllipsisEnabled(enabled: Boolean) {
        boundsEllipsisEnabled = enabled
        ellipsize = if (boundsEllipsisEnabled && !focusedState) TextUtils.TruncateAt.END else null
    }

    fun setAllowMultilineInput(allowMultiline: Boolean) {
        if (allowMultilineInput == allowMultiline) return
        allowMultilineInput = allowMultiline
        setHorizontallyScrolling(!(allowMultilineInput && focusedState))
    }

    /**
     * Switches IME between URL mode (`TYPE_TEXT_VARIATION_URI`, no autocomplete suppression) and
     * natural text mode (AI Mode / Canvas / Create Image: auto-correct, sentence caps).
     */
    fun setUseNaturalTextIme(naturalTextIme: Boolean) {
        if (useNaturalTextIme == naturalTextIme) return
        useNaturalTextIme = naturalTextIme
        if (naturalTextIme && hasAutocomplete()) {
            setAutocompleteText(
                userText = getTextWithoutAutocomplete(),
                inlineAutocompleteText = null,
                additionalText = null,
                siteSearchLabel = null
            )
        }
        if (focusedState) {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            if (imm != null && imm.isActive(this)) {
                imm.restartInput(this)
            }
        }
    }

    override fun shouldAutocomplete(): Boolean = !useNaturalTextIme && super.shouldAutocomplete()

    fun setUseNaturalTextDirection(naturalTextDirection: Boolean) {
        if (useNaturalTextDirection == naturalTextDirection) return
        useNaturalTextDirection = naturalTextDirection
        fixupTextDirection()
    }

    fun setOriginEndIndex(index: Int) {
        originEndIndex = index.coerceAtLeast(0)
    }

    override fun onFocusChanged(
        focused: Boolean,
        direction: Int,
        previouslyFocusedRect: Rect?
    ) {
        if (isReparenting()) {
            super.onFocusChanged(focused, direction, previouslyFocusedRect)
            return
        }
        focusedState = focused
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        if (focused) {
            setIgnoreTextChangesForAutocomplete(false)
        }
        isHorizontalFadingEdgeEnabled = !focused
        updateCursorVisibility()
        fixupTextDirection()
        if (boundsEllipsisEnabled) {
            ellipsize = if (focused) null else TextUtils.TruncateAt.END
            if (focused) {
                text?.removeSpan(BoundsEllipsisSpan.INSTANCE)
                limitDisplayableLength(updateExistingSpan = true)
            }
        }
    }

    override fun setCursorVisible(visible: Boolean) {
        desiredCursorVisible = visible
        updateCursorVisibility()
    }

    private fun updateCursorVisibility() {
        super.setCursorVisible(desiredCursorVisible && hasWindowFocus() && isFocused)
    }

    override fun getRightFadingEdgeStrength(): Float = UrlBarRules.computeRightFadingEdgeStrength()

    override fun getLeftFadingEdgeStrength(): Float = UrlBarRules.computeLeftFadingEdgeStrength(scrollX)

    override fun onTextChanged(text: CharSequence?, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        lastMeasuredTextWidth = -1
        limitDisplayableLength(updateExistingSpan = false)
    }

    override fun setText(text: CharSequence?, type: BufferType?) {
        super.setText(text, type)
        fixupTextDirection()
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val connection = super.onCreateInputConnection(outAttrs)
        if (!allowKeyboardLearning) {
            outAttrs.imeOptions = outAttrs.imeOptions or EditorInfoCompat.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        if (useNaturalTextIme) {
            outAttrs.inputType = outAttrs.inputType and EditorInfo.TYPE_TEXT_FLAG_NO_SUGGESTIONS.inv()
            outAttrs.inputType = outAttrs.inputType or
                EditorInfo.TYPE_TEXT_FLAG_AUTO_CORRECT or
                EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
            val editable = text
            val selStart = selectionStart
            if (editable != null && selStart >= 0) {
                outAttrs.initialCapsMode = TextUtils.getCapsMode(editable, selStart, outAttrs.inputType)
            }
        } else {
            outAttrs.inputType = outAttrs.inputType or EditorInfo.TYPE_TEXT_VARIATION_URI
        }
        outAttrs.inputType = outAttrs.inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE.inv()
        outAttrs.imeOptions = outAttrs.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION.inv()
        return connection
    }

    override fun onTextContextMenuItem(id: Int): Boolean {
        if (id == android.R.id.paste && isFocused) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val rawPaste = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            val sanitized = UrlBarRules.sanitizeClipboardText(rawPaste)
            if (sanitized != null) {
                val editable = text
                if (editable != null) {
                    val start = min(selectionStart.coerceAtLeast(0), selectionEnd.coerceAtLeast(0))
                    val end = maxOf(selectionStart.coerceAtLeast(0), selectionEnd.coerceAtLeast(0))
                    editable.replace(start, end, sanitized)
                    Selection.setSelection(editable, start + sanitized.length)
                    return true
                }
            }
        }
        return super.onTextContextMenuItem(id)
    }

    override fun getAccessibilityClassName(): CharSequence =
        if (isEnabled) super.getAccessibilityClassName() else TextView::class.java.name

    /** Cached text width capped at 150 chars with surrogate-pair safety (`UrlBar.getTextWidth()`). */
    @Px
    fun getTextWidth(): Int {
        var textToMeasure: CharSequence? = text
        if (TextUtils.isEmpty(textToMeasure)) {
            textToMeasure = hint
            if (TextUtils.isEmpty(textToMeasure)) return 0
        }
        val source = textToMeasure!!
        val totalLength = source.length
        val lengthToMeasure = UrlBarRules.computeSafeMeasurementLength(source)
        val textSize = paint.textSize

        val cached = lastMeasuredText
        if (lastMeasuredTextWidth >= 0 &&
            textSize == lastMeasuredTextSize &&
            totalLength == lastMeasuredTextLength &&
            cached != null &&
            cached.length == lengthToMeasure &&
            TextUtils.regionMatches(source, 0, cached, 0, lengthToMeasure)
        ) {
            return lastMeasuredTextWidth
        }

        val measuredSubstr = source.subSequence(0, lengthToMeasure).toString()
        val width = if (lengthToMeasure == totalLength) {
            min(
                UrlBarConstants.MAX_REPORTED_TEXT_WIDTH_PX,
                ceil(paint.measureText(measuredSubstr).toDouble()).toInt()
            )
        } else {
            UrlBarConstants.MAX_REPORTED_TEXT_WIDTH_PX
        }
        lastMeasuredText = measuredSubstr
        lastMeasuredTextSize = textSize
        lastMeasuredTextLength = totalLength
        lastMeasuredTextWidth = width
        return width
    }

    private fun fixupTextDirection() {
        val spec = UrlBarRules.resolveTextDirectionMode(
            textLength = length(),
            isFocused = focusedState,
            useNaturalTextDirection = useNaturalTextDirection
        )
        textDirection = spec.textDirection
        textAlignment = spec.textAlignment
    }

    private fun limitDisplayableLength(updateExistingSpan: Boolean) {
        val editable = text ?: return
        val maxLength = UrlBarConstants.MAX_DISPLAYABLE_LENGTH
        val textLength = editable.length
        val boundsStart = if (textLength > maxLength &&
            editable.getSpanEnd(BoundsEllipsisSpan.INSTANCE) == textLength
        ) {
            editable.getSpanStart(BoundsEllipsisSpan.INSTANCE)
        } else {
            -1
        }
        val range = UrlBarRules.computeDisplayableEllipsisRange(
            text = editable,
            originEndIndex = originEndIndex,
            boundsSpanStart = boundsStart,
            maxLength = maxLength,
            isFocused = focusedState,
            boundsEllipsisEnabled = boundsEllipsisEnabled
        )
        if (range == null) {
            if (didEllipsizeTextHint) editable.removeSpan(EllipsisSpan.INSTANCE)
            didEllipsizeTextHint = false
            return
        }
        didEllipsizeTextHint = true
        if (!updateExistingSpan && focusedState && editable.getSpanStart(EllipsisSpan.INSTANCE) >= 0) {
            return
        }
        if (editable.getSpanStart(EllipsisSpan.INSTANCE) != range.start ||
            editable.getSpanEnd(EllipsisSpan.INSTANCE) != range.end
        ) {
            editable.setSpan(
                EllipsisSpan.INSTANCE,
                range.start,
                range.end,
                Editable.SPAN_INCLUSIVE_EXCLUSIVE
            )
        }
    }

    /** Replacement span drawing `\u2026` with per-font-size width caching (`UrlBar.EllipsisSpan`). */
    open class EllipsisSpan : ReplacementSpan() {
        private val widthCache = SparseIntArray()
        private var cachedTypeface: Typeface? = null
        private var cachedLocales: LocaleList? = null

        override fun getSize(
            paint: Paint,
            text: CharSequence,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?
        ): Int {
            val tf = paint.typeface
            val loc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) paint.textLocales else null
            if (cachedTypeface != tf || cachedLocales != loc) {
                widthCache.clear()
                cachedTypeface = tf
                cachedLocales = loc
            }
            val key = java.lang.Float.floatToRawIntBits(paint.textSize)
            val cached = widthCache.get(key, -1)
            if (cached >= 0) return cached
            val width = ceil(paint.measureText(UrlBarConstants.ELLIPSIS).toDouble()).toInt()
            widthCache.put(key, width)
            return width
        }

        override fun draw(
            canvas: Canvas,
            text: CharSequence,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint
        ) {
            canvas.drawText(UrlBarConstants.ELLIPSIS, x, y.toFloat(), paint)
        }

        companion object {
            val INSTANCE = EllipsisSpan()
        }
    }

    class BoundsEllipsisSpan : EllipsisSpan() {
        companion object {
            val INSTANCE = BoundsEllipsisSpan()
        }
    }
}
