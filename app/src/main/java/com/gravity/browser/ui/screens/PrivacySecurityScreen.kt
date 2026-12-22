package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.model.BrowserPrivacySettings
import com.gravity.browser.model.JsSecurityMode
import com.gravity.browser.model.PreloadPagesMode
import com.gravity.browser.model.SafeBrowsingMode
import com.gravity.browser.model.SecureDnsMode
import com.gravity.browser.model.ThirdPartyCookiesMode
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily

/* ==================== Exact Sampled Tokens from image_66960ef0 & image_38f4a087 ==================== */

private val SwitchOffTrack = Color(0xFFE3E8EB)
private val SwitchOffOutline = Color(0xFF6D7779)
private val SwitchOffThumb = Color(0xFF6D7779)
private val FooterLinkTeal = Color(0xFF016877)

private enum class PrivacyDialogKind {
    NONE,
    DELETE_DATA,
    PRIVACY_GUIDE,
    COOKIES,
    DNT,
    PRELOAD,
    SAFE_BROWSING,
    SECURE_CONNECTIONS,
    SECURE_DNS,
    JS_SECURITY,
    GOOGLE_SERVICES,
    HELP
}

/**
 * Pixel-exact Privacy and security screen matching image_66960ef0.png and image_38f4a087.png,
 * with every row wired to live persisted settings dialogs and real WebView/CookieManager controls.
 */
@Composable
fun PrivacySecurityScreen(
    settings: BrowserPrivacySettings,
    onUpdateSettings: (BrowserPrivacySettings) -> Unit,
    onClearBrowsingData: (clearHistory: Boolean, clearCookies: Boolean, clearCache: Boolean, clearSiteData: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var activeDialog by remember { mutableStateOf(PrivacyDialogKind.NONE) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChromiumSettingsBg)
            .navigationBarsPadding()
            .testTag("privacy_security_screen")
    ) {
        ChromiumSettingsTopBar(
            title = "Privacy and security",
            onBack = onBack,
            onHelpClick = { activeDialog = PrivacyDialogKind.HELP },
            backTestTag = "privacy_back_button"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)
        ) {
            item(key = "header_privacy") {
                Text(
                    text = "Privacy",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = ChromiumSettingsSectionInk,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 12.dp)
                )
            }

            item(key = "privacy_group") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PrivacyCardRow(
                        title = "Delete browsing data",
                        subtitle = "Delete history, cookies, site data, cache...",
                        isFirst = true,
                        onClick = { activeDialog = PrivacyDialogKind.DELETE_DATA },
                        testTag = "privacy_delete_data"
                    )
                    PrivacyCardRow(
                        title = "Privacy guide",
                        subtitle = "Review key privacy and security controls",
                        onClick = { activeDialog = PrivacyDialogKind.PRIVACY_GUIDE },
                        testTag = "privacy_guide"
                    )
                    PrivacyCardRow(
                        title = "Third-party cookies",
                        subtitle = settings.thirdPartyCookiesMode.summary,
                        onClick = { activeDialog = PrivacyDialogKind.COOKIES },
                        testTag = "privacy_cookies"
                    )
                    PrivacyCardRow(
                        title = "Send a 'Do Not Track' request",
                        subtitle = if (settings.sendDoNotTrack) "On" else "Off",
                        onClick = { activeDialog = PrivacyDialogKind.DNT },
                        testTag = "privacy_dnt"
                    )
                    PrivacyCardRow(
                        title = "Preload pages",
                        subtitle = settings.preloadPagesMode.summary,
                        onClick = { activeDialog = PrivacyDialogKind.PRELOAD },
                        testTag = "privacy_preload"
                    )
                    PrivacyToggleCardRow(
                        title = "Lock Incognito tabs when you\nleave Chrome",
                        subtitle = "Use screen lock to see open\nIncognito tabs",
                        checked = settings.lockIncognitoTabs,
                        isLast = true,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(lockIncognitoTabs = it))
                        },
                        testTag = "privacy_lock_incognito"
                    )
                }
            }

            item(key = "header_security") {
                Text(
                    text = "Security",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = ChromiumSettingsSectionInk,
                    modifier = Modifier.padding(start = 16.dp, top = 26.dp, bottom = 12.dp)
                )
            }

            item(key = "security_group") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PrivacyCardRow(
                        title = "Safe Browsing",
                        subtitle = settings.safeBrowsingMode.summary,
                        isFirst = true,
                        onClick = { activeDialog = PrivacyDialogKind.SAFE_BROWSING },
                        testTag = "security_safe_browsing"
                    )
                    PrivacyToggleCardRow(
                        title = "Warn you if a password was\ncompromised in a data breach",
                        subtitle = "When you use a password, Chrome\nwarns you if it has been published\nonline. When doing this, your\npasswords and usernames are\nencrypted, so they can't be read by\nanyone, including Google.",
                        checked = settings.warnCompromisedPasswords,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(warnCompromisedPasswords = it))
                        },
                        testTag = "security_warn_passwords"
                    )
                    PrivacyCardRow(
                        title = "Always use secure connections",
                        subtitle = if (settings.alwaysUseSecureConnections) {
                            "Warns you for insecure public sites"
                        } else {
                            "Off — insecure HTTP sites allowed"
                        },
                        onClick = { activeDialog = PrivacyDialogKind.SECURE_CONNECTIONS },
                        testTag = "security_secure_connections"
                    )
                    PrivacyCardRow(
                        title = "Use secure DNS",
                        subtitle = settings.secureDnsMode.summary,
                        onClick = { activeDialog = PrivacyDialogKind.SECURE_DNS },
                        testTag = "security_secure_dns"
                    )
                    PrivacyCardRow(
                        title = "JavaScript optimisation and security",
                        subtitle = settings.jsSecurityMode.summary,
                        onClick = { activeDialog = PrivacyDialogKind.JS_SECURITY },
                        testTag = "security_js_mode"
                    )
                    PrivacyToggleCardRow(
                        title = "Access payment methods",
                        subtitle = "Allow sites to check if you have\npayment methods saved",
                        checked = settings.accessPaymentMethods,
                        isLast = true,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(accessPaymentMethods = it))
                        },
                        testTag = "security_payment_methods"
                    )
                }
            }

            item(key = "privacy_footer") {
                val footerText = buildAnnotatedString {
                    append("For more settings that use data to improve your Chrome experience, go to ")
                    withStyle(
                        SpanStyle(
                            color = FooterLinkTeal,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append("Google services")
                    }
                    append(".")
                }
                Text(
                    text = footerText,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = ChromiumSettingsSubtitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            activeDialog = PrivacyDialogKind.GOOGLE_SERVICES
                        }
                        .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 8.dp)
                )
            }
        }
    }

    /* ==================== Working Interactive Backend Dialogs ==================== */

    when (activeDialog) {
        PrivacyDialogKind.NONE -> Unit

        PrivacyDialogKind.DELETE_DATA -> {
            var clearHistory by remember { mutableStateOf(true) }
            var clearCookies by remember { mutableStateOf(true) }
            var clearCache by remember { mutableStateOf(true) }
            var clearSiteData by remember { mutableStateOf(true) }

            AlertDialog(
                onDismissRequest = { activeDialog = PrivacyDialogKind.NONE },
                containerColor = ChromiumSettingsCardBg,
                title = { Text("Delete browsing data", fontFamily = PlusJakartaSansFamily, color = ChromiumSettingsInk) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ClearOptionCheckRow("Browsing history", clearHistory) { clearHistory = it }
                        ClearOptionCheckRow("Cookies and site data", clearCookies) { clearCookies = it }
                        ClearOptionCheckRow("Cached images and files", clearCache) { clearCache = it }
                        ClearOptionCheckRow("Web storage & form data", clearSiteData) { clearSiteData = it }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = PrivacyDialogKind.NONE }) {
                        Text("Cancel", color = ChromiumSettingsTeal)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onClearBrowsingData(clearHistory, clearCookies, clearCache, clearSiteData)
                            activeDialog = PrivacyDialogKind.NONE
                        }
                    ) {
                        Text("Delete data", color = Color(0xFFB3261E), fontWeight = FontWeight.Medium)
                    }
                }
            )
        }

        PrivacyDialogKind.PRIVACY_GUIDE -> {
            PrivacyGuideDialog(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.COOKIES -> {
            SingleChoiceSettingsDialog(
                title = "Third-party cookies",
                options = ThirdPartyCookiesMode.entries.map { it to it.label },
                selected = settings.thirdPartyCookiesMode,
                onSelect = {
                    onUpdateSettings(settings.copy(thirdPartyCookiesMode = it))
                    activeDialog = PrivacyDialogKind.NONE
                },
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.DNT -> {
            ToggleInfoDialog(
                title = "Send a 'Do Not Track' request",
                body = "When turned on, the browser attaches the DNT: 1 header to outgoing web requests asking websites not to track your activity.",
                checked = settings.sendDoNotTrack,
                onToggle = {
                    onUpdateSettings(settings.copy(sendDoNotTrack = it))
                    activeDialog = PrivacyDialogKind.NONE
                },
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.PRELOAD -> {
            SingleChoiceSettingsDialog(
                title = "Preload pages",
                options = PreloadPagesMode.entries.map { it to it.label },
                selected = settings.preloadPagesMode,
                onSelect = {
                    onUpdateSettings(settings.copy(preloadPagesMode = it))
                    activeDialog = PrivacyDialogKind.NONE
                },
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.SAFE_BROWSING -> {
            SingleChoiceSettingsDialog(
                title = "Safe Browsing",
                options = SafeBrowsingMode.entries.map { it to it.label },
                selected = settings.safeBrowsingMode,
                onSelect = {
                    onUpdateSettings(settings.copy(safeBrowsingMode = it))
                    activeDialog = PrivacyDialogKind.NONE
                },
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.SECURE_CONNECTIONS -> {
            ToggleInfoDialog(
                title = "Always use secure connections",
                body = "Upgrades http:// links to https:// automatically and warns you before connecting to insecure public websites.",
                checked = settings.alwaysUseSecureConnections,
                onToggle = {
                    onUpdateSettings(settings.copy(alwaysUseSecureConnections = it))
                    activeDialog = PrivacyDialogKind.NONE
                },
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.SECURE_DNS -> {
            SingleChoiceSettingsDialog(
                title = "Use secure DNS",
                options = SecureDnsMode.entries.map { it to it.label },
                selected = settings.secureDnsMode,
                onSelect = {
                    onUpdateSettings(settings.copy(secureDnsMode = it))
                    activeDialog = PrivacyDialogKind.NONE
                },
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.JS_SECURITY -> {
            SingleChoiceSettingsDialog(
                title = "JavaScript optimisation and security",
                options = JsSecurityMode.entries.map { it to it.label },
                selected = settings.jsSecurityMode,
                onSelect = {
                    onUpdateSettings(settings.copy(jsSecurityMode = it))
                    activeDialog = PrivacyDialogKind.NONE
                },
                onDismiss = { activeDialog = PrivacyDialogKind.NONE }
            )
        }

        PrivacyDialogKind.GOOGLE_SERVICES -> {
            AlertDialog(
                onDismissRequest = { activeDialog = PrivacyDialogKind.NONE },
                containerColor = ChromiumSettingsCardBg,
                title = { Text("Google services", fontFamily = PlusJakartaSansFamily, color = ChromiumSettingsInk) },
                text = {
                    Text(
                        text = "All privacy and security choices on this screen are stored locally on your device and applied directly to the built-in WebView engine.",
                        fontFamily = InterFontFamily,
                        color = ChromiumSettingsSubtitle
                    )
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = PrivacyDialogKind.NONE }) {
                        Text("Close", color = ChromiumSettingsTeal, fontWeight = FontWeight.Medium)
                    }
                }
            )
        }

        PrivacyDialogKind.HELP -> {
            AlertDialog(
                onDismissRequest = { activeDialog = PrivacyDialogKind.NONE },
                containerColor = ChromiumSettingsCardBg,
                title = { Text("Privacy and security help", fontFamily = PlusJakartaSansFamily, color = ChromiumSettingsInk) },
                text = {
                    Text(
                        text = "Tap any setting to update how cookies, JavaScript, Safe Browsing, Do Not Track headers, HTTPS upgrades, and browsing data cleanup behave.",
                        fontFamily = InterFontFamily,
                        color = ChromiumSettingsSubtitle
                    )
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = PrivacyDialogKind.NONE }) {
                        Text("Got it", color = ChromiumSettingsTeal, fontWeight = FontWeight.Medium)
                    }
                }
            )
        }
    }
}

/* ==================== Segmented Cards & Exact M3 Toggle Switch ==================== */

@Composable
private fun PrivacyCardRow(
    title: String,
    subtitle: String,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(
        topStart = if (isFirst) 24.dp else 6.dp,
        topEnd = if (isFirst) 24.dp else 6.dp,
        bottomStart = if (isLast) 24.dp else 6.dp,
        bottomEnd = if (isLast) 24.dp else 6.dp
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = ChromiumSettingsCardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                lineHeight = 22.sp,
                color = ChromiumSettingsInk
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 19.5.sp,
                color = ChromiumSettingsSubtitle
            )
        }
    }
}

@Composable
private fun PrivacyToggleCardRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(
        topStart = if (isFirst) 24.dp else 6.dp,
        topEnd = if (isFirst) 24.dp else 6.dp,
        bottomStart = if (isLast) 24.dp else 6.dp,
        bottomEnd = if (isLast) 24.dp else 6.dp
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .testTag(testTag),
        shape = shape,
        color = ChromiumSettingsCardBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.5.sp,
                    lineHeight = 22.sp,
                    color = ChromiumSettingsInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 19.5.sp,
                    color = ChromiumSettingsSubtitle
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            ChromiumM3Switch(checked = checked)
        }
    }
}

/**
 * Pixel-exact Material 3 pill toggle matching image_66960ef0.png (OFF) and image_38f4a087.png (ON).
 */
@Composable
internal fun ChromiumM3Switch(checked: Boolean) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) ChromiumSettingsTeal else SwitchOffTrack,
        animationSpec = tween(160),
        label = "switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) ChromiumSettingsTeal else SwitchOffOutline,
        animationSpec = tween(160),
        label = "switch_border"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else SwitchOffThumb,
        animationSpec = tween(160),
        label = "switch_thumb"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 16.dp,
        animationSpec = tween(160),
        label = "switch_thumb_size"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 8.dp,
        animationSpec = tween(160),
        label = "switch_thumb_offset"
    )

    Box(
        modifier = Modifier
            .width(52.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(width = 1.8.dp, color = borderColor, shape = CircleShape),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun ClearOptionCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = ChromiumSettingsTeal)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 15.sp,
            color = ChromiumSettingsInk
        )
    }
}

@Composable
private fun <T> SingleChoiceSettingsDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChromiumSettingsCardBg,
        title = {
            Text(title, fontFamily = PlusJakartaSansFamily, color = ChromiumSettingsInk)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.RadioButton) { onSelect(value) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChromiumRadioIndicator(selected = value == selected)
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = label,
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = ChromiumSettingsInk
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ChromiumSettingsTeal)
            }
        }
    )
}

@Composable
private fun ToggleInfoDialog(
    title: String,
    body: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChromiumSettingsCardBg,
        title = { Text(title, fontFamily = PlusJakartaSansFamily, color = ChromiumSettingsInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(body, fontFamily = InterFontFamily, fontSize = 14.sp, color = ChromiumSettingsSubtitle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(!checked) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (checked) "On" else "Off",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = ChromiumSettingsInk
                    )
                    ChromiumM3Switch(checked = checked)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = ChromiumSettingsTeal, fontWeight = FontWeight.Medium)
            }
        }
    )
}

@Composable
private fun PrivacyGuideDialog(
    settings: BrowserPrivacySettings,
    onUpdateSettings: (BrowserPrivacySettings) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val stepTitle = when (step) {
        0 -> "Step 1 of 3 · Third-party cookies"
        1 -> "Step 2 of 3 · Safe Browsing"
        else -> "Step 3 of 3 · Do Not Track"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChromiumSettingsCardBg,
        title = { Text(stepTitle, fontFamily = PlusJakartaSansFamily, fontSize = 18.sp, color = ChromiumSettingsInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (step) {
                    0 -> ThirdPartyCookiesMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings(settings.copy(thirdPartyCookiesMode = mode)) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChromiumRadioIndicator(selected = settings.thirdPartyCookiesMode == mode)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(mode.label, fontFamily = InterFontFamily, fontSize = 14.5.sp, color = ChromiumSettingsInk)
                        }
                    }
                    1 -> SafeBrowsingMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings(settings.copy(safeBrowsingMode = mode)) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChromiumRadioIndicator(selected = settings.safeBrowsingMode == mode)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(mode.label, fontFamily = InterFontFamily, fontSize = 14.5.sp, color = ChromiumSettingsInk)
                        }
                    }
                    else -> {
                        Text(
                            text = "Attach the DNT: 1 header to outgoing requests asking websites not to track you.",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = ChromiumSettingsSubtitle
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings(settings.copy(sendDoNotTrack = !settings.sendDoNotTrack)) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Send Do Not Track", fontFamily = InterFontFamily, fontSize = 15.sp, color = ChromiumSettingsInk)
                            ChromiumM3Switch(checked = settings.sendDoNotTrack)
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (step > 0) step-- else onDismiss() }) {
                Text(if (step > 0) "Back" else "Close", color = ChromiumSettingsTeal)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (step < 2) step++ else onDismiss() }) {
                Text(if (step < 2) "Next" else "Finish", color = ChromiumSettingsTeal, fontWeight = FontWeight.Medium)
            }
        }
    )
}
