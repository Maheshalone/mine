package com.gravity.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gravity.browser.model.ShortcutItem
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily

/* ==================== Exact Screenshot Palette Tokens ==================== */

private val ShortcutMenuSurface = Color(0xFFFCFCFD)
private val ShortcutMenuBorder = Color(0xFFEAECEF)
private val ShortcutMenuText = Color(0xFF1A1C1E)

private val ShortcutTeal = Color(0xFF005F6D)
private val ShortcutTealSelectionBg = Color(0xFFC4DCE0)
private val ShortcutLabelMuted = Color(0xFF474A4E)
private val ShortcutUnderlineMuted = Color(0xFF494D50)
private val ShortcutDialogWhite = Color(0xFFFFFFFF)

/**
 * Pixel-exact long-press shortcut context menu matching Screenshot 1 (`image_dee9c048.png`):
 * clean rounded white popup, no icons, exact 7 items in order.
 */
@Composable
fun ShortcutContextMenuOverlay(
    shortcut: ShortcutItem?,
    anchorOffsetPx: IntOffset,
    containerWidthPx: Int,
    containerHeightPx: Int,
    onDismiss: () -> Unit,
    onOpenInNewTab: (ShortcutItem) -> Unit,
    onOpenInNewTabInGroup: (ShortcutItem) -> Unit,
    onOpenInIncognitoTab: (ShortcutItem) -> Unit,
    onOpenInNewWindow: (ShortcutItem) -> Unit,
    onDownloadLink: (ShortcutItem) -> Unit,
    onRemove: (ShortcutItem) -> Unit,
    onTogglePin: (ShortcutItem) -> Unit
) {
    val visible = shortcut != null
    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    val density = LocalDensity.current
    val menuWidthPx = with(density) { 268.dp.roundToPx() }
    val menuHeightPx = with(density) { 378.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }

    val clampedX = if (containerWidthPx > 0) {
        val preferred = if (anchorOffsetPx.x + menuWidthPx + marginPx > containerWidthPx) {
            containerWidthPx - menuWidthPx - marginPx
        } else {
            anchorOffsetPx.x
        }
        preferred.coerceIn(marginPx, (containerWidthPx - menuWidthPx - marginPx).coerceAtLeast(marginPx))
    } else {
        marginPx
    }

    val clampedY = if (containerHeightPx > 0) {
        anchorOffsetPx.y.coerceIn(
            marginPx,
            (containerHeightPx - menuHeightPx - marginPx).coerceAtLeast(marginPx)
        )
    } else {
        anchorOffsetPx.y.coerceAtLeast(marginPx)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("shortcut_context_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(120)) + scaleIn(
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0.25f, 0.1f),
                animationSpec = tween(150)
            ),
            exit = fadeOut(animationSpec = tween(90)) + scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.25f, 0.1f),
                animationSpec = tween(90)
            ),
            modifier = Modifier.offset { IntOffset(clampedX, clampedY) }
        ) {
            shortcut?.let { item ->
                Surface(
                    modifier = Modifier
                        .width(268.dp)
                        .testTag("shortcut_context_menu"),
                    shape = RoundedCornerShape(24.dp),
                    color = ShortcutMenuSurface,
                    shadowElevation = 10.dp,
                    border = BorderStroke(0.6.dp, ShortcutMenuBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        ShortcutContextMenuItem(
                            label = "Open in new tab",
                            onClick = { onDismiss(); onOpenInNewTab(item) },
                            testTag = "shortcut_menu_new_tab"
                        )
                        ShortcutContextMenuItem(
                            label = "Open in new tab in group",
                            onClick = { onDismiss(); onOpenInNewTabInGroup(item) },
                            testTag = "shortcut_menu_new_tab_group"
                        )
                        ShortcutContextMenuItem(
                            label = "Open in Incognito tab",
                            onClick = { onDismiss(); onOpenInIncognitoTab(item) },
                            testTag = "shortcut_menu_incognito"
                        )
                        ShortcutContextMenuItem(
                            label = "Open in new window",
                            onClick = { onDismiss(); onOpenInNewWindow(item) },
                            testTag = "shortcut_menu_new_window"
                        )
                        ShortcutContextMenuItem(
                            label = "Download link",
                            onClick = { onDismiss(); onDownloadLink(item) },
                            testTag = "shortcut_menu_download"
                        )
                        ShortcutContextMenuItem(
                            label = "Remove",
                            onClick = { onDismiss(); onRemove(item) },
                            testTag = "shortcut_menu_remove"
                        )
                        ShortcutContextMenuItem(
                            label = if (item.isPinned) "Unpin this shortcut" else "Pin this shortcut",
                            onClick = { onDismiss(); onTogglePin(item) },
                            testTag = "shortcut_menu_pin"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutContextMenuItem(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp)
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.5.sp,
            letterSpacing = (-0.1).sp,
            color = ShortcutMenuText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Pixel-exact "Add shortcut" dialog matching Screenshot 2 (`image_5c00da4b.png`):
 * single-underline Name & URL inputs, deep teal #005F6D accents, pre-filled and pre-selected
 * "https://example.com" with soft teal highlight #C4DCE0, Cancel text button, and teal pill Save button.
 */
@Composable
fun AddShortcutDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, url: String) -> Unit
) {
    val defaultUrl = "https://example.com"
    var nameValue by remember { mutableStateOf("") }
    var urlFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = defaultUrl,
                selection = TextRange(0, defaultUrl.length)
            )
        )
    }
    var isNameFocused by remember { mutableStateOf(false) }
    var isUrlFocused by remember { mutableStateOf(true) }
    val urlFocusRequester = remember { FocusRequester() }

    val customSelectionColors = remember {
        TextSelectionColors(
            handleColor = ShortcutTeal,
            backgroundColor = ShortcutTealSelectionBg
        )
    }

    LaunchedEffect(Unit) {
        runCatching { urlFocusRequester.requestFocus() }
    }

    val handleSave = {
        if (urlFieldValue.text.isNotBlank()) {
            onSave(nameValue.trim(), urlFieldValue.text.trim())
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 360.dp)
                .testTag("add_shortcut_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = ShortcutDialogWhite,
            shadowElevation = 6.dp
        ) {
            CompositionLocalProvider(LocalTextSelectionColors provides customSelectionColors) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 22.dp)
                ) {
                    Text(
                        text = "Add shortcut",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 23.sp,
                        lineHeight = 28.sp,
                        color = ShortcutMenuText
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Name Field (crisp underline style matching Screenshot 2)
                    UnderlineShortcutField(
                        label = "Name",
                        value = nameValue,
                        onValueChange = { nameValue = it },
                        isFocused = isNameFocused,
                        onFocusChange = { isNameFocused = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { urlFocusRequester.requestFocus() }),
                        testTag = "add_shortcut_name_input"
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // URL Field (pre-filled + highlighted "https://example.com" matching Screenshot 2)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "URL",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            color = if (isUrlFocused) ShortcutTeal else ShortcutLabelMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        BasicTextField(
                            value = urlFieldValue,
                            onValueChange = { urlFieldValue = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 16.5.sp,
                                color = ShortcutMenuText
                            ),
                            cursorBrush = SolidColor(ShortcutTeal),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { handleSave() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(urlFocusRequester)
                                .onFocusChanged { isUrlFocused = it.isFocused }
                                .padding(bottom = 8.dp)
                                .testTag("add_shortcut_url_input")
                        )
                        HorizontalDivider(
                            thickness = if (isUrlFocused) 2.dp else 1.dp,
                            color = if (isUrlFocused) ShortcutTeal else ShortcutUnderlineMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(34.dp))

                    // Bottom Cancel + Save pill buttons (exact match to Screenshot 2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("add_shortcut_cancel_button")
                        ) {
                            Text(
                                text = "Cancel",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = ShortcutTeal
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Button(
                            onClick = handleSave,
                            enabled = urlFieldValue.text.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShortcutTeal,
                                contentColor = ShortcutDialogWhite,
                                disabledContainerColor = Color(0xFFB8CFD3),
                                disabledContentColor = ShortcutDialogWhite
                            ),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("add_shortcut_save_button")
                        ) {
                            Text(
                                text = "Save",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnderlineShortcutField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    testTag: String
) {
    val showFloatingLabel = isFocused || value.isNotEmpty()
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showFloatingLabel) {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                color = if (isFocused) ShortcutTeal else ShortcutLabelMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (!showFloatingLabel) {
                Text(
                    text = label,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.5.sp,
                    color = ShortcutLabelMuted
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.5.sp,
                    color = ShortcutMenuText
                ),
                cursorBrush = SolidColor(ShortcutTeal),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onFocusChange(it.isFocused) }
                    .testTag(testTag)
            )
        }
        HorizontalDivider(
            thickness = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) ShortcutTeal else ShortcutUnderlineMuted
        )
    }
}
