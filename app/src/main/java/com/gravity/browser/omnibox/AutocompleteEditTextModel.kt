package com.gravity.browser.omnibox

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.Selection
import android.text.Spannable
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.KeyEvent
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.InputMethodManager

/**
 * Port of Chromium's `AutocompleteEditTextModelBase` and `SpannableAutocompleteEditTextModel`.
 *
 * Manages inline autocomplete text cleanly inside [AutocompleteEditText] using an
 * [InputConnectionWrapper] so IME composition (including CJK keyboards) is never clobbered
 * by programmatic autocomplete suffix updates.
 */
interface AutocompleteEditTextModelBase {

    interface Delegate {
        fun getText(): Editable?
        fun getSelectionStart(): Int
        fun getSelectionEnd(): Int
        fun setSelection(start: Int, end: Int)
        fun replaceAllTextFromAutocomplete(text: String)
        fun onAutocompleteTextStateChanged(updateDisplay: Boolean)
        fun getKeyboardPackageName(): String
        fun setInputIsMultilineEligible(isMultilineEligible: Boolean)
        fun super_dispatchKeyEvent(event: KeyEvent): Boolean
        fun setSiteSearchChip(keyword: String?)
        fun onUpdateSelectionForTesting(selStart: Int, selEnd: Int)
        fun isFocused(): Boolean
        fun setCursorVisible(visible: Boolean)
        fun append(text: CharSequence)
        fun clearFocus()
    }

    fun setIgnoreTextChangeFromAutocomplete(ignore: Boolean)
    fun getTextWithoutAutocomplete(): String
    fun getTextWithAutocomplete(): String
    fun getAdditionalText(): String?
    fun hasAutocomplete(): Boolean
    fun shouldAutocomplete(): Boolean
    fun onFocusChanged(focused: Boolean)
    fun onSetText(text: CharSequence)
    fun onTextChanged(text: CharSequence, start: Int, lengthBefore: Int, lengthAfter: Int)
    fun onSelectionChanged(selStart: Int, selEnd: Int)
    fun onPaste()
    fun setAutocompleteText(
        userText: CharSequence,
        inlineAutocompleteText: CharSequence?,
        additionalText: String?,
        siteSearchLabel: String?
    )
    fun onCreateInputConnection(target: InputConnection?): InputConnection?
    fun getInputConnection(): InputConnection?
    fun dispatchKeyEvent(event: KeyEvent): Boolean
    fun isDeleteByWord(event: KeyEvent): Boolean
    fun shouldIgnoreAccessibilityEvent(): Boolean
    fun setIncognitoColorsEnabled(enabled: Boolean)
}

/**
 * Marker span used to identify inline autocomplete text inside the [Editable] buffer.
 */
internal class AutocompleteMarkerSpan

/**
 * Native Kotlin implementation mirroring Chromium's `SpannableAutocompleteEditTextModel`.
 */
class SpannableAutocompleteEditTextModel(
    private val delegate: AutocompleteEditTextModelBase.Delegate,
    private val context: Context
) : AutocompleteEditTextModelBase {

    private var ignoreTextChangeFromAutocomplete = true
    private var inInternalUpdate = false
    private var batchEditNestCount = 0
    private var lastEditWasDelete = false
    private var lastEditWasPaste = false
    private var hasAutocompleteSpan = false
    private var incognitoColors = false

    private var userText: String = ""
    private var autocompleteSuffix: String = ""
    private var additionalText: String? = null
    private var activeSiteSearchLabel: String? = null
    private var currentInputConnection: InputConnectionWrapperImpl? = null

    private fun autocompleteHighlightColor(): Int =
        if (incognitoColors) Color.parseColor("#394B63") else Color.parseColor("#C2D9F9")

    private fun autocompleteTextColor(): Int =
        if (incognitoColors) Color.parseColor("#E8EAED") else Color.parseColor("#1F1F1F")

    override fun setIncognitoColorsEnabled(enabled: Boolean) {
        if (incognitoColors == enabled) return
        incognitoColors = enabled
        val editable = delegate.getText() ?: return
        if (hasAutocompleteSpan) {
            applyAutocompleteSpanColor(editable)
        }
    }

    override fun setIgnoreTextChangeFromAutocomplete(ignore: Boolean) {
        ignoreTextChangeFromAutocomplete = ignore
    }

    override fun getTextWithoutAutocomplete(): String {
        val editable = delegate.getText() ?: return userText
        if (!hasAutocompleteSpan) return editable.toString()
        val marker = editable.getSpans(0, editable.length, AutocompleteMarkerSpan::class.java)
            .firstOrNull()
            ?: return editable.toString()
        val start = editable.getSpanStart(marker)
        return if (start in 0..editable.length) {
            editable.subSequence(0, start).toString()
        } else {
            editable.toString()
        }
    }

    override fun getTextWithAutocomplete(): String =
        delegate.getText()?.toString() ?: (userText + autocompleteSuffix)

    override fun getAdditionalText(): String? = additionalText

    override fun hasAutocomplete(): Boolean =
        hasAutocompleteSpan && autocompleteSuffix.isNotEmpty()

    override fun shouldAutocomplete(): Boolean {
        if (ignoreTextChangeFromAutocomplete || lastEditWasDelete) return false
        val editable = delegate.getText() ?: return false
        if (hasComposingSpan(editable)) return false
        val selStart = delegate.getSelectionStart()
        val selEnd = delegate.getSelectionEnd()
        val userLen = getTextWithoutAutocomplete().length
        return selStart == userLen && (selEnd == userLen || (hasAutocompleteSpan && selEnd == editable.length))
    }

    override fun onFocusChanged(focused: Boolean) {
        if (focused) {
            delegate.setCursorVisible(true)
        } else {
            clearAutocompleteSpan()
            delegate.setCursorVisible(false)
        }
    }

    override fun onSetText(text: CharSequence) {
        if (inInternalUpdate) return
        userText = text.toString()
        autocompleteSuffix = ""
        hasAutocompleteSpan = false
        additionalText = null
        lastEditWasDelete = false
    }

    override fun onTextChanged(
        text: CharSequence,
        start: Int,
        lengthBefore: Int,
        lengthAfter: Int
    ) {
        if (inInternalUpdate) return

        lastEditWasDelete = lengthAfter < lengthBefore
        val raw = text.toString()
        if (hasAutocompleteSpan) {
            // User modified the buffer; strip the old autocomplete suffix spans cleanly.
            val editable = delegate.getText()
            if (editable != null) {
                removeAutocompleteSpans(editable)
            }
            hasAutocompleteSpan = false
            autocompleteSuffix = ""
        }
        userText = raw
        if (!ignoreTextChangeFromAutocomplete && batchEditNestCount == 0) {
            delegate.onAutocompleteTextStateChanged(updateDisplay = true)
        }
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        if (inInternalUpdate) return
        delegate.onUpdateSelectionForTesting(selStart, selEnd)
        val editable = delegate.getText() ?: return
        if (hasAutocompleteSpan && selStart != selEnd) {
            val marker = editable.getSpans(0, editable.length, AutocompleteMarkerSpan::class.java)
                .firstOrNull()
            if (marker != null) {
                val acStart = editable.getSpanStart(marker)
                if (selStart != acStart) {
                    // User tapped somewhere inside the text — commit or drop autocomplete cleanly.
                    clearAutocompleteSpan()
                }
            }
        }
    }

    override fun onPaste() {
        lastEditWasPaste = true
    }

    override fun setAutocompleteText(
        userText: CharSequence,
        inlineAutocompleteText: CharSequence?,
        additionalText: String?,
        siteSearchLabel: String?
    ) {
        val editable = delegate.getText() ?: return
        if (!delegate.isFocused()) return

        this.additionalText = additionalText
        if (siteSearchLabel != activeSiteSearchLabel) {
            activeSiteSearchLabel = siteSearchLabel
            delegate.setSiteSearchChip(siteSearchLabel)
        }

        val cleanUser = userText.toString()
        val currentUser = getTextWithoutAutocomplete()
        if (!currentUser.equals(cleanUser, ignoreCase = true)) {
            return
        }

        val suffix = inlineAutocompleteText?.toString().orEmpty()
        if (suffix.isEmpty()) {
            if (hasAutocompleteSpan) {
                removeAutocompleteTextKeepingUserText(editable)
            }
            return
        }

        if (hasComposingSpan(editable) || lastEditWasDelete) return

        inInternalUpdate = true
        try {
            removeAutocompleteSpans(editable)
            val userLen = currentUser.length
            val existingSuffix = editable.subSequence(userLen, editable.length).toString()
            if (existingSuffix != suffix) {
                editable.replace(userLen, editable.length, suffix)
            }
            val totalLen = editable.length
            if (totalLen > userLen) {
                editable.setSpan(
                    AutocompleteMarkerSpan(),
                    userLen,
                    totalLen,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                editable.setSpan(
                    BackgroundColorSpan(autocompleteHighlightColor()),
                    userLen,
                    totalLen,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                editable.setSpan(
                    ForegroundColorSpan(autocompleteTextColor()),
                    userLen,
                    totalLen,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                Selection.setSelection(editable, userLen, totalLen)
                this.userText = currentUser
                autocompleteSuffix = suffix
                hasAutocompleteSpan = true
            }
        } finally {
            inInternalUpdate = false
        }
    }

    override fun onCreateInputConnection(target: InputConnection?): InputConnection? {
        if (target == null) return null
        val wrapped = InputConnectionWrapperImpl(target)
        currentInputConnection = wrapped
        return wrapped
    }

    override fun getInputConnection(): InputConnection? = currentInputConnection

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isKeyDown = event.action == KeyEvent.ACTION_DOWN
        val keyCode = event.keyCode

        // Backspace rejects inline autocomplete suffix first before removing user characters.
        if (isKeyDown && keyCode == KeyEvent.KEYCODE_DEL && hasAutocompleteSpan) {
            val editable = delegate.getText()
            if (editable != null) {
                lastEditWasDelete = true
                removeAutocompleteTextKeepingUserText(editable)
                delegate.onAutocompleteTextStateChanged(updateDisplay = true)
                return true
            }
        }

        // Ctrl+Backspace / Alt+Backspace word deletion.
        if (isKeyDown && isDeleteByWord(event)) {
            val editable = delegate.getText()
            if (editable != null) {
                if (hasAutocompleteSpan) {
                    removeAutocompleteTextKeepingUserText(editable)
                }
                val selEnd = delegate.getSelectionEnd().coerceIn(0, editable.length)
                val deleteFrom = findPreviousWordBoundary(editable, selEnd)
                if (deleteFrom < selEnd) {
                    lastEditWasDelete = true
                    editable.delete(deleteFrom, selEnd)
                    Selection.setSelection(editable, deleteFrom)
                    delegate.onAutocompleteTextStateChanged(updateDisplay = true)
                    return true
                }
            }
        }

        // Right arrow accepts inline autocomplete text cleanly.
        if (isKeyDown && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && hasAutocompleteSpan) {
            val editable = delegate.getText()
            if (editable != null) {
                commitAutocompleteSuffix(editable)
                return true
            }
        }

        return delegate.super_dispatchKeyEvent(event)
    }

    override fun isDeleteByWord(event: KeyEvent): Boolean =
        event.keyCode == KeyEvent.KEYCODE_DEL &&
            (event.isCtrlPressed || event.isAltPressed)

    override fun shouldIgnoreAccessibilityEvent(): Boolean =
        inInternalUpdate || ignoreTextChangeFromAutocomplete

    private fun clearAutocompleteSpan() {
        val editable = delegate.getText() ?: return
        removeAutocompleteSpans(editable)
        hasAutocompleteSpan = false
        autocompleteSuffix = ""
    }

    private fun removeAutocompleteTextKeepingUserText(editable: Editable) {
        val marker = editable.getSpans(0, editable.length, AutocompleteMarkerSpan::class.java)
            .firstOrNull()
        inInternalUpdate = true
        try {
            if (marker != null) {
                val start = editable.getSpanStart(marker)
                removeAutocompleteSpans(editable)
                if (start in 0..editable.length) {
                    editable.delete(start, editable.length)
                    Selection.setSelection(editable, start)
                }
            } else {
                removeAutocompleteSpans(editable)
            }
            userText = editable.toString()
            autocompleteSuffix = ""
            hasAutocompleteSpan = false
        } finally {
            inInternalUpdate = false
        }
    }

    private fun commitAutocompleteSuffix(editable: Editable) {
        inInternalUpdate = true
        try {
            removeAutocompleteSpans(editable)
            val end = editable.length
            Selection.setSelection(editable, end)
            userText = editable.toString()
            autocompleteSuffix = ""
            hasAutocompleteSpan = false
        } finally {
            inInternalUpdate = false
        }
        delegate.onAutocompleteTextStateChanged(updateDisplay = true)
    }

    private fun removeAutocompleteSpans(editable: Editable) {
        editable.getSpans(0, editable.length, AutocompleteMarkerSpan::class.java).forEach { marker ->
            val start = editable.getSpanStart(marker)
            val end = editable.getSpanEnd(marker)
            editable.getSpans(start, end, BackgroundColorSpan::class.java).forEach { editable.removeSpan(it) }
            editable.getSpans(start, end, ForegroundColorSpan::class.java).forEach { editable.removeSpan(it) }
            editable.removeSpan(marker)
        }
    }

    private fun applyAutocompleteSpanColor(editable: Editable) {
        editable.getSpans(0, editable.length, AutocompleteMarkerSpan::class.java).forEach { marker ->
            val start = editable.getSpanStart(marker)
            val end = editable.getSpanEnd(marker)
            if (start in 0..end && end <= editable.length) {
                editable.getSpans(start, end, BackgroundColorSpan::class.java).forEach { editable.removeSpan(it) }
                editable.getSpans(start, end, ForegroundColorSpan::class.java).forEach { editable.removeSpan(it) }
                editable.setSpan(
                    BackgroundColorSpan(autocompleteHighlightColor()),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                editable.setSpan(
                    ForegroundColorSpan(autocompleteTextColor()),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
    }

    private fun hasComposingSpan(editable: Spannable): Boolean =
        BaseInputConnection.getComposingSpanStart(editable) != -1

    private fun findPreviousWordBoundary(text: CharSequence, cursor: Int): Int {
        var idx = cursor.coerceIn(0, text.length)
        while (idx > 0 && text[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !text[idx - 1].isWhitespace()) idx--
        return idx
    }

    private inner class InputConnectionWrapperImpl(
        target: InputConnection
    ) : InputConnectionWrapper(target, true) {

        override fun beginBatchEdit(): Boolean {
            batchEditNestCount++
            return super.beginBatchEdit()
        }

        override fun endBatchEdit(): Boolean {
            batchEditNestCount = (batchEditNestCount - 1).coerceAtLeast(0)
            val res = super.endBatchEdit()
            if (batchEditNestCount == 0 && !inInternalUpdate && !ignoreTextChangeFromAutocomplete) {
                delegate.onAutocompleteTextStateChanged(updateDisplay = true)
            }
            return res
        }

        override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
            if (hasAutocompleteSpan) {
                delegate.getText()?.let { removeAutocompleteTextKeepingUserText(it) }
            }
            lastEditWasDelete = false
            return super.setComposingText(text, newCursorPosition)
        }

        override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
            val incoming = text?.toString().orEmpty()
            if (hasAutocompleteSpan && incoming.isNotEmpty()) {
                val editable = delegate.getText()
                if (editable != null) {
                    removeAutocompleteTextKeepingUserText(editable)
                }
            }
            lastEditWasDelete = false
            if (lastEditWasPaste && incoming.length > 1) {
                lastEditWasPaste = false
                val sanitized = OmniboxViewUtil.sanitizeTextForPaste(incoming)
                return super.commitText(sanitized, newCursorPosition)
            }
            return super.commitText(text, newCursorPosition)
        }

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            if (hasAutocompleteSpan && beforeLength > 0 && afterLength == 0) {
                delegate.getText()?.let { editable ->
                    lastEditWasDelete = true
                    removeAutocompleteTextKeepingUserText(editable)
                    delegate.onAutocompleteTextStateChanged(updateDisplay = true)
                    // Restart input softly so IME tracks the updated selection bounds.
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.updateSelection(
                        (delegate as? android.view.View) ?: return true,
                        editable.length,
                        editable.length,
                        -1,
                        -1
                    )
                    return true
                }
            }
            if (beforeLength > 0) {
                lastEditWasDelete = true
            }
            return super.deleteSurroundingText(beforeLength, afterLength)
        }
    }
}
