package com.gravity.browser.omnibox

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Reusable native Chromium [AutocompleteEditText] wrapper for Jetpack Compose.
 *
 * Keeps a single native [AutocompleteEditText] instance alive across layout transitions
 * (e.g., compact pill <-> expanded multi-line card) using Chromium's `beginReparenting()` /
 * `endReparenting(focused)` flow so active IME compositions are never lost.
 */
@Composable
fun rememberNativeAutocompleteEditText(
    context: Context
): AutocompleteEditText = remember(context) {
    UrlBar(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        background = null
        setPadding(0, 0, 0, 0)
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f)
        typeface = Typeface.DEFAULT
        setTextColor(Color.parseColor("#1F1F1F"))
        setHintTextColor(Color.parseColor("#444746"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { textCursorDrawable?.setTint(Color.parseColor("#016877")) }
        }
        inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_URI or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        isSingleLine = true
        maxLines = 1
        onFinishNativeInitialization()
        setIgnoreTextChangesForAutocomplete(false)
    }
}

@Composable
fun NativeAutocompleteOmniboxInput(
    editText: AutocompleteEditText,
    placeholder: String,
    isExpandedMultiline: Boolean,
    isIncognito: Boolean,
    siteSearchLabel: String?,
    inlineAutocompleteSuffix: String?,
    additionalText: String?,
    shouldRequestFocus: Boolean,
    userTextForAutocomplete: String,
    onUserTextChanged: (userText: String, fullText: String, hasAutocomplete: Boolean) -> Unit,
    onSubmit: (submittedText: String) -> Unit,
    onSiteSearchCleared: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnUserTextChanged by rememberUpdatedState(onUserTextChanged)
    val latestOnSubmit by rememberUpdatedState(onSubmit)
    val latestOnSiteSearchCleared by rememberUpdatedState(onSiteSearchCleared)

    DisposableEffect(editText) {
        editText.autocompleteStateListener = { userText, fullText, hasAutocomplete ->
            latestOnUserTextChanged(userText, fullText, hasAutocomplete)
        }
        editText.onSiteSearchClearedByBackspace = {
            latestOnSiteSearchCleared()
        }
        editText.setOnEditorActionListener { _, actionId, event ->
            val isAction = actionId == EditorInfo.IME_ACTION_GO ||
                actionId == EditorInfo.IME_ACTION_SEND ||
                actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event != null && event.action == KeyEvent.ACTION_DOWN &&
                    event.keyCode == KeyEvent.KEYCODE_ENTER)
            if (isAction) {
                val submitted = editText.getTextWithAutocomplete()
                latestOnSubmit(submitted)
                true
            } else {
                false
            }
        }
        onDispose {
            editText.autocompleteStateListener = null
            editText.onSiteSearchClearedByBackspace = null
            editText.setOnEditorActionListener(null)
        }
    }

    LaunchedEffect(editText, isIncognito) {
        editText.setIncognitoColorsEnabled(isIncognito)
        if (editText is UrlBar) {
            editText.allowKeyboardLearning = !isIncognito
        }
    }

    LaunchedEffect(editText, placeholder) {
        editText.hint = placeholder
    }

    LaunchedEffect(editText, isExpandedMultiline) {
        val currentSelection = editText.selectionEnd.coerceAtLeast(0)
        if (editText is UrlBar) {
            editText.setAllowMultilineInput(isExpandedMultiline)
            editText.setUseNaturalTextIme(isExpandedMultiline)
        }
        editText.setSingleLine(!isExpandedMultiline)
        if (isExpandedMultiline) {
            editText.maxLines = UrlBarConstants.MULTILINE_EDIT_MAX_LINES
            editText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f)
            editText.imeOptions = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            editText.inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_AUTO_CORRECT or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        } else {
            editText.maxLines = 1
            editText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f)
            editText.imeOptions = EditorInfo.IME_ACTION_GO or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            editText.inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_URI or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        editText.setSelection(currentSelection.coerceIn(0, editText.text?.length ?: 0))
    }

    LaunchedEffect(editText, siteSearchLabel) {
        editText.setSiteSearchChip(siteSearchLabel)
    }

    // Apply live inline autocomplete cleanly without clobbering IME composition.
    LaunchedEffect(editText, userTextForAutocomplete, inlineAutocompleteSuffix, additionalText, siteSearchLabel) {
        if (editText.shouldAutocomplete()) {
            editText.setAutocompleteText(
                userText = userTextForAutocomplete,
                inlineAutocompleteText = inlineAutocompleteSuffix,
                additionalText = additionalText,
                siteSearchLabel = siteSearchLabel
            )
        }
    }

    LaunchedEffect(editText, shouldRequestFocus) {
        if (shouldRequestFocus) {
            editText.post {
                if (editText.requestFocus()) {
                    val imm = editText.context.getSystemService(Context.INPUT_METHOD_SERVICE)
                        as? InputMethodManager
                    imm?.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
                }
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            // Properly detach with Chromium's reparenting protocol to preserve active IME session.
            val wasFocused = editText.isFocused
            val existingParent = editText.parent as? ViewGroup
            if (existingParent != null) {
                editText.beginReparenting()
                existingParent.removeView(editText)
            }
            FrameLayout(ctx).apply {
                addView(
                    editText,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER_VERTICAL
                    )
                )
                if (existingParent != null) {
                    post { editText.endReparenting(wasFocused) }
                }
            }
        },
        update = { container ->
            if (editText.parent !== container) {
                val wasFocused = editText.isFocused
                (editText.parent as? ViewGroup)?.let { prev ->
                    editText.beginReparenting()
                    prev.removeView(editText)
                }
                container.addView(
                    editText,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER_VERTICAL
                    )
                )
                container.post { editText.endReparenting(wasFocused) }
            }
        },
        modifier = modifier.testTag("omnibox_text_input")
    )
}
