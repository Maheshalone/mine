package com.gravity.browser.omnibox

import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.EditText
import androidx.annotation.CallSuper
import androidx.annotation.VisibleForTesting
import com.gravity.browser.omnibox.OmniboxUrlEmphasizer.UrlEmphasisSpan

/**
 * Pure Kotlin parity rules extracted from Chromium's
 * `org.chromium.chrome.browser.omnibox.AutocompleteEditText`.
 */
object AutocompleteEditTextRules {

    /** Paste-via-keystrokes heuristic matching `AutocompleteEditText.onTextChanged()`. */
    fun isKeystrokePaste(
        start: Int,
        lengthBefore: Int,
        lengthAfter: Int,
        onSanitizing: Boolean,
        ignoreTextChangesForAutocomplete: Boolean
    ): Boolean = start == 0 &&
        (lengthAfter - lengthBefore) > 1 &&
        !onSanitizing &&
        !ignoreTextChangesForAutocomplete

    /** Accessibility suppression rule matching `AutocompleteEditText.shouldIgnoreAccessibilityEvent()`. */
    fun shouldIgnoreAccessibilityEvent(
        ignoreTextChangesForAutocomplete: Boolean,
        modelShouldIgnore: Boolean,
        eventType: Int
    ): Boolean = (ignoreTextChangesForAutocomplete || modelShouldIgnore) &&
        (eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED ||
            eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED)

    /** Site search chip width clamp matching `AutocompleteEditText.computeSiteSearchChipWidth()`. */
    fun computeSiteSearchChipWidthPx(intrinsicWidthPx: Int, viewWidthPx: Int): Int =
        if (viewWidthPx > 0) minOf(intrinsicWidthPx, viewWidthPx / 2) else intrinsicWidthPx
}

/**
 * Native Kotlin port of Chromium's `org.chromium.chrome.browser.omnibox.AutocompleteEditText`.
 *
 * An Android [EditText] that renders inline autocomplete text as highlighted suffix selection,
 * preserves IME compositions during autocomplete and reparenting, sanitizes pasted text via
 * [OmniboxViewUtil.sanitizeTextForPaste], manages a native [SiteSearchChipDrawable], and supports
 * incognito color palettes.
 */
open class AutocompleteEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.editTextStyle
) : EditText(context, attrs, defStyleAttr), AutocompleteEditTextModelBase.Delegate {

    private var model: AutocompleteEditTextModelBase? = null
    private var ignoreTextChangesForAutocomplete = true
    private var lastEditWasPaste = false
    private var onSanitizing = false
    private var nativeInitialized = false

    /**
     * Whether default TextView scrolling should be disabled because autocomplete has been added.
     * Keeps user-entered text visible instead of jumping to the end of the autocomplete suffix.
     */
    private var disableTextScrollingFromAutocomplete = false

    private var trackedOnKeyListener: OnKeyListener? = null

    /** Whether Omnibox-specific focus handling is suspended during reparenting. */
    private var ignoreFocusChangesWhileReparenting = false

    /** Whether [beginReparenting] put the view into the temporarily-detached state. */
    private var temporarilyDetachedForReparenting = false

    private var incognitoColorsEnabled = false
    private var siteSearchChipDrawable: SiteSearchChipDrawable? = null

    /** Optional listener hook for Compose/Mediator integration without requiring subclassing. */
    var autocompleteStateListener: ((userText: String, fullText: String, hasAutocomplete: Boolean) -> Unit)? = null
    var onSiteSearchClearedByBackspace: (() -> Unit)? = null

    init {
        addTextWatcherForPaste()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                textCursorDrawable?.setTint(Color.parseColor("#016877"))
            }
        }
        highlightColor = Color.parseColor("#C2D9F9")
    }

    /**
     * Add a watcher to sanitize the text if it was pasted. Some IMEs paste text as a series
     * of keystrokes rather than invoking the clipboard paste action directly.
     */
    private fun addTextWatcherForPaste() {
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(editable: Editable?) {
                if (editable == null) return
                if (wasLastEditPaste() && !ignoreTextChangesForAutocomplete) {
                    onSanitizing = true
                    val text = editable.toString()
                    val sanitizedText = sanitizeTextForPaste(text)
                    if (text != sanitizedText) {
                        editable.replace(0, editable.length, sanitizedText, 0, sanitizedText.length)
                    }
                    onSanitizing = false
                }
            }
        })
    }

    @VisibleForTesting
    open fun sanitizeTextForPaste(s: String): String =
        if (nativeInitialized) OmniboxViewUtil.sanitizeTextForPaste(s) else s

    /** Signals that it is safe to invoke full omnibox sanitization logic. */
    fun onFinishNativeInitialization() {
        nativeInitialized = true
    }

    private fun ensureModel(): AutocompleteEditTextModelBase {
        model?.let { return it }
        val created = SpannableAutocompleteEditTextModel(this, context)
        created.setIncognitoColorsEnabled(incognitoColorsEnabled)
        created.setIgnoreTextChangeFromAutocomplete(true)
        created.onFocusChanged(hasFocus())
        val editable = text
        if (editable != null) {
            created.onSetText(editable)
            created.onTextChanged(editable, 0, 0, editable.length)
        }
        created.onSelectionChanged(selectionStart, selectionEnd)
        if (lastEditWasPaste) created.onPaste()
        created.setIgnoreTextChangeFromAutocomplete(ignoreTextChangesForAutocomplete)
        model = created
        return created
    }

    /** Sets whether text changes should trigger autocomplete. */
    fun setIgnoreTextChangesForAutocomplete(ignoreAutocomplete: Boolean) {
        ignoreTextChangesForAutocomplete = ignoreAutocomplete
        model?.setIgnoreTextChangeFromAutocomplete(ignoreAutocomplete)
    }

    /** Returns the user text without the inline autocomplete suffix. */
    fun getTextWithoutAutocomplete(): String {
        val m = model ?: return text?.toString().orEmpty()
        return m.getTextWithoutAutocomplete()
    }

    /** Returns text that includes inline autocomplete suffix. */
    fun getTextWithAutocomplete(): String {
        val m = model ?: return text?.toString().orEmpty()
        return m.getTextWithAutocomplete()
    }

    /**
     * Returns additional text presented in the omnibox indicating the destination of the
     * default match (e.g. URL when autocompleting a page title).
     */
    @VisibleForTesting
    fun getAdditionalText(): String? = model?.getAdditionalText()

    /** Returns whether any inline autocomplete text is currently active. */
    fun hasAutocomplete(): Boolean = model?.hasAutocomplete() == true

    /** Whether we want to be showing inline autocomplete results right now. */
    open fun shouldAutocomplete(): Boolean = model?.shouldAutocomplete() == true

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        model?.onSelectionChanged(selStart, selEnd)
        super.onSelectionChanged(selStart, selEnd)
    }

    override fun onFocusChanged(
        focused: Boolean,
        direction: Int,
        previouslyFocusedRect: Rect?
    ) {
        if (ignoreFocusChangesWhileReparenting) {
            super.onFocusChanged(focused, direction, previouslyFocusedRect)
            return
        }
        model?.onFocusChanged(focused)
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        if (!focused) isCursorVisible = false
    }

    /** Returns whether the view is being reparented and Omnibox focus handling is suspended. */
    internal fun isReparenting(): Boolean = ignoreFocusChangesWhileReparenting

    /**
     * Prepares the view to be moved to a new parent without disturbing the IME session.
     * Must be paired with [endReparenting].
     */
    fun beginReparenting() {
        ignoreFocusChangesWhileReparenting = true
        if (isFocused) {
            temporarilyDetachedForReparenting = true
            dispatchStartTemporaryDetach()
        }
    }

    /**
     * Completes a move started with [beginReparenting] and applies the target focus state.
     */
    fun endReparenting(focused: Boolean) {
        if (focused) {
            ignoreFocusChangesWhileReparenting = temporarilyDetachedForReparenting
            requestFocus()
            ignoreFocusChangesWhileReparenting = false
            finishTemporaryDetachForReparenting()
        } else {
            ignoreFocusChangesWhileReparenting = false
            finishTemporaryDetachForReparenting()
            clearFocus()
        }
    }

    private fun finishTemporaryDetachForReparenting() {
        if (!temporarilyDetachedForReparenting) return
        temporarilyDetachedForReparenting = false
        dispatchFinishTemporaryDetach()
    }

    override fun bringPointIntoView(offset: Int): Boolean {
        if (disableTextScrollingFromAutocomplete) return false
        return super.bringPointIntoView(offset)
    }

    override fun onPreDraw(): Boolean {
        var retVal = super.onPreDraw()
        if (disableTextScrollingFromAutocomplete) {
            disableTextScrollingFromAutocomplete = false
            bringPointIntoView(selectionStart)
            retVal = true
        }
        return retVal
    }

    /** Call this when text is pasted from the clipboard. */
    @CallSuper
    fun onPaste() {
        lastEditWasPaste = true
        model?.onPaste()
    }

    override fun onTextContextMenuItem(id: Int): Boolean {
        if (id == android.R.id.paste || id == android.R.id.pasteAsPlainText) {
            onPaste()
        }
        return super.onTextContextMenuItem(id)
    }

    /**
     * Autocompletes the text and selects the suggested suffix without moving the viewport
     * past the user's last typed character.
     */
    fun setAutocompleteText(
        userText: CharSequence,
        inlineAutocompleteText: CharSequence?,
        additionalText: String?,
        siteSearchLabel: String?
    ) {
        val emptyAutocomplete = TextUtils.isEmpty(inlineAutocompleteText)
        if (!emptyAutocomplete) disableTextScrollingFromAutocomplete = true
        ensureModel().setAutocompleteText(
            userText,
            inlineAutocompleteText,
            additionalText,
            siteSearchLabel
        )
    }

    override fun onTextChanged(
        text: CharSequence?,
        start: Int,
        lengthBefore: Int,
        lengthAfter: Int
    ) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        lastEditWasPaste = AutocompleteEditTextRules.isKeystrokePaste(
            start = start,
            lengthBefore = lengthBefore,
            lengthAfter = lengthAfter,
            onSanitizing = onSanitizing,
            ignoreTextChangesForAutocomplete = ignoreTextChangesForAutocomplete
        )
        if (text != null) {
            model?.onTextChanged(text, start, lengthBefore, lengthAfter)
        }
    }

    override fun setText(text: CharSequence?, type: BufferType?) {
        disableTextScrollingFromAutocomplete = false
        val safeText = text ?: ""
        if (isTextEquivalentToExistingText(safeText)) {
            model?.onSetText(safeText)
            return
        }
        super.setText(safeText, type)
        model?.onSetText(safeText)
    }

    /**
     * Returns whether setting [text] would leave the URL-emphasis state unchanged.
     */
    protected open fun isTextEquivalentToExistingText(text: CharSequence): Boolean {
        val currentText = getText() ?: return false
        return TextUtils.equals(currentText, text) &&
            OmniboxViewUtil.haveEquivalentSpans(currentText, text, UrlEmphasisSpan::class.java)
    }

    override fun sendAccessibilityEventUnchecked(event: AccessibilityEvent) {
        if (shouldIgnoreAccessibilityEvent(event)) return
        super.sendAccessibilityEventUnchecked(event)
    }

    override fun sendAccessibilityEvent(eventType: Int) {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (am?.isTouchExplorationEnabled == true) {
            super.sendAccessibilityEvent(eventType)
        }
    }

    private fun shouldIgnoreAccessibilityEvent(event: AccessibilityEvent): Boolean =
        AutocompleteEditTextRules.shouldIgnoreAccessibilityEvent(
            ignoreTextChangesForAutocomplete = ignoreTextChangesForAutocomplete,
            modelShouldIgnore = model?.shouldIgnoreAccessibilityEvent() == true,
            eventType = event.eventType
        )

    @VisibleForTesting
    fun getInputConnection(): InputConnection? = model?.getInputConnection()

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val target = super.onCreateInputConnection(outAttrs)
        if (target == null && model == null) return null
        return ensureModel().onCreateInputConnection(target)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val keyListener = trackedOnKeyListener
        return try {
            super.setOnKeyListener(null)
            if (keyListener != null && keyListener.onKey(this, event.keyCode, event)) {
                return true
            }
            if (event.action == KeyEvent.ACTION_DOWN &&
                event.keyCode == KeyEvent.KEYCODE_DEL &&
                siteSearchChipDrawable != null &&
                text.isNullOrEmpty()
            ) {
                setSiteSearchChip(null)
                onSiteSearchClearedByBackspace?.invoke()
                return true
            }
            model?.dispatchKeyEvent(event) ?: super.dispatchKeyEvent(event)
        } finally {
            super.setOnKeyListener(keyListener)
        }
    }

    override fun onKeyPreIme(keyCode: Int, event: KeyEvent): Boolean {
        if (model?.isDeleteByWord(event) == true) {
            if (dispatchKeyEvent(event)) return true
        }
        return super.onKeyPreIme(keyCode, event)
    }

    override fun setOnKeyListener(listener: OnKeyListener?) {
        super.setOnKeyListener(listener)
        trackedOnKeyListener = listener
    }

    private fun dispatchKeyEventToModel(event: KeyEvent) {
        model?.dispatchKeyEvent(event)
    }

    override fun super_dispatchKeyEvent(event: KeyEvent): Boolean = super.dispatchKeyEvent(event)

    /** Returns whether the current UrlBar input has been pasted from the clipboard. */
    fun wasLastEditPaste(): Boolean = lastEditWasPaste

    override fun replaceAllTextFromAutocomplete(text: String) {
        setIgnoreTextChangesForAutocomplete(true)
        setText(text)
        setSelection(text.length)
        setIgnoreTextChangesForAutocomplete(false)
        autocompleteStateListener?.invoke(text, text, false)
    }

    override fun onAutocompleteTextStateChanged(updateDisplay: Boolean) {
        autocompleteStateListener?.invoke(
            getTextWithoutAutocomplete(),
            getTextWithAutocomplete(),
            hasAutocomplete()
        )
    }

    override fun getKeyboardPackageName(): String {
        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )
        return defaultIme ?: ""
    }

    override fun setInputIsMultilineEligible(isMultilineEligible: Boolean) = Unit

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val chip = siteSearchChipDrawable ?: return
        if (w == oldw) return

        val targetWidth = computeSiteSearchChipWidth(chip, w)
        if (targetWidth == chip.bounds.width()) return

        chip.setBounds(0, 0, targetWidth, chip.intrinsicHeight)
        val drawables = compoundDrawablesRelative
        setCompoundDrawablesRelative(chip, drawables[1], drawables[2], drawables[3])
    }

    /** Sets whether to use Chromium incognito colors on the editor and site search chip. */
    fun setIncognitoColorsEnabled(enabled: Boolean) {
        if (incognitoColorsEnabled == enabled) return
        incognitoColorsEnabled = enabled
        model?.setIncognitoColorsEnabled(enabled)
        siteSearchChipDrawable?.setIncognitoColorsEnabled(context, enabled)
        if (enabled) {
            setTextColor(com.gravity.browser.omnibox.styles.SemanticColorUtils.DARK_ON_SURFACE)
            setHintTextColor(com.gravity.browser.omnibox.styles.SemanticColorUtils.DARK_ON_SURFACE_VARIANT)
            highlightColor = Color.parseColor("#394B63")
        } else {
            setTextColor(com.gravity.browser.omnibox.styles.SemanticColorUtils.LIGHT_ON_SURFACE)
            setHintTextColor(com.gravity.browser.omnibox.styles.SemanticColorUtils.LIGHT_ON_SURFACE_VARIANT)
            highlightColor = Color.parseColor("#C2D9F9")
        }
    }

    override fun setSiteSearchChip(keyword: String?) {
        siteSearchChipDrawable = if (!keyword.isNullOrBlank()) {
            SiteSearchChipDrawable(context, keyword, incognitoColorsEnabled).also { chip ->
                chip.layoutDirection = layoutDirection
                val targetWidth = computeSiteSearchChipWidth(chip, width)
                chip.setBounds(0, 0, targetWidth, chip.intrinsicHeight)
            }
        } else {
            null
        }
        val drawables = compoundDrawablesRelative
        setCompoundDrawablesRelative(
            siteSearchChipDrawable,
            drawables[1],
            drawables[2],
            drawables[3]
        )
    }

    fun hasSiteSearchChip(): Boolean = siteSearchChipDrawable != null

    fun maybeAcceptInlineSuggestion(event: KeyEvent) {
        val onKeyListener = trackedOnKeyListener
        try {
            super.setOnKeyListener(null)
            dispatchKeyEventToModel(event)
        } finally {
            super.setOnKeyListener(onKeyListener)
        }
    }

    override fun onUpdateSelectionForTesting(selStart: Int, selEnd: Int) = Unit

    internal fun setModelForTesting(testModel: AutocompleteEditTextModelBase) {
        model = testModel
    }

    internal fun getModelForTesting(): AutocompleteEditTextModelBase? = model

    companion object {
        internal fun computeSiteSearchChipWidth(drawable: Drawable, viewWidth: Int): Int =
            AutocompleteEditTextRules.computeSiteSearchChipWidthPx(drawable.intrinsicWidth, viewWidth)
    }
}
