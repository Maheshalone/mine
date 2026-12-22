package com.gravity.browser.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.gravity.browser.extensions.ExtensionManifestParser
import com.gravity.browser.extensions.GravityExtensionRuntime
import com.gravity.browser.extensions.InstalledExtension
import com.gravity.browser.ui.theme.BrowserAccentBlue
import com.gravity.browser.ui.theme.BrowserPureWhite
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.launch
import java.io.File

private val ExtBg = Color(0xFFF6F8FC)
private val ExtCardBorder = Color(0xFFE3E8F0)
private val ExtInkPrimary = Color(0xFF171C1F)
private val ExtInkSecondary = Color(0xFF5F6368)
private val ExtAccentIndigo = Color(0xFF3949AB)
private val ExtVerifiedGreen = Color(0xFF137333)
private val ExtVerifiedBg = Color(0xFFE6F4EA)
private val ExtPillBg = Color(0xFFEFF3FA)
private val ExtDangerRed = Color(0xFFC5221F)

/**
 * Gravity Browser Extensions Manager screen.
 * Installs, verifies, configures, and executes real `.crx` (CRX2/CRX3) & `.zip` Chrome extensions
 * via `GravityExtensionRuntime`.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtensionsScreen(
    runtime: GravityExtensionRuntime,
    activePageUrl: String?,
    onBack: () -> Unit,
    onReloadActiveTab: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isInstalling by remember { mutableStateOf(false) }
    var activePopupExt by remember { mutableStateOf<InstalledExtension?>(null) }
    var detailsExtId by remember { mutableStateOf<String?>(null) }
    var pendingUninstallExt by remember { mutableStateOf<InstalledExtension?>(null) }

    val openPackageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isInstalling = true
            scope.launch {
                val outcome = runtime.installFromUri(uri)
                isInstalling = false
                if (outcome.extension != null) {
                    val ext = outcome.extension
                    val rulesNote = if (ext.loadedDnrRuleCount > 0) {
                        " (${ext.loadedDnrRuleCount} DNR rules)"
                    } else {
                        ""
                    }
                    onShowToast("Installed ${ext.name} v${ext.version}$rulesNote")
                } else {
                    onShowToast(outcome.errorMessage ?: "Failed to install extension")
                }
            }
        }
    }

    fun launchPicker() {
        openPackageLauncher.launch(
            arrayOf(
                "application/x-chrome-extension",
                "application/zip",
                "application/octet-stream",
                "*/*"
            )
        )
    }

    BackHandler {
        when {
            activePopupExt != null -> activePopupExt = null
            detailsExtId != null -> detailsExtId = null
            else -> onBack()
        }
    }

    val installedList = runtime.extensions
    val activeCount = installedList.count { it.enabled }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ExtBg)
            .testTag("extensions_screen")
    ) {
        // Top App Bar
        Surface(
            color = BrowserPureWhite,
            shadowElevation = 0.5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("extensions_back_button")
                            .semantics { contentDescription = "Back" }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = ExtInkPrimary,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Extensions",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp,
                            color = ExtInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Gravity Chromium Bridge • MV2 / MV3",
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            color = ExtInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { launchPicker() },
                        enabled = !isInstalling,
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrowserAccentBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(end = 6.dp)
                            .testTag("extensions_install_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Install",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }
                }

                if (isInstalling) {
                    LinearProgressIndicator(
                        color = BrowserAccentBlue,
                        trackColor = ExtPillBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else {
                    HorizontalDivider(thickness = 0.7.dp, color = ExtCardBorder)
                }
            }
        }

        // Scrollable body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Engine Telemetry & Supported APIs Card
                item(key = "runtime_summary") {
                    RuntimeTelemetryCard(
                        installedCount = installedList.size,
                        activeCount = activeCount,
                        loadedRules = runtime.totalLoadedDnrRules,
                        blockedCount = runtime.totalBlockedRequests
                    )
                }

                if (installedList.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyExtensionsCard(
                            isInstalling = isInstalling,
                            onInstallClick = { launchPicker() }
                        )
                    }
                } else {
                    items(items = installedList, key = { it.id }) { ext ->
                        ExtensionCard(
                            ext = ext,
                            iconFile = runtime.getExtensionIconFile(ext),
                            onToggleEnabled = { enabled ->
                                runtime.setExtensionEnabled(ext.id, enabled)
                                onShowToast(
                                    if (enabled) "Enabled ${ext.name}" else "Disabled ${ext.name}"
                                )
                            },
                            onOpenPopup = { activePopupExt = ext },
                            onOpenDetails = { detailsExtId = ext.id },
                            onRequestRemove = { pendingUninstallExt = ext }
                        )
                    }
                }
            }
        }
    }

    // Real Extension Action Popup Dialog
    activePopupExt?.let { popupExt ->
        ExtensionPopupDialog(
            ext = popupExt,
            iconFile = runtime.getExtensionIconFile(popupExt),
            runtime = runtime,
            onDismiss = { activePopupExt = null }
        )
    }

    // Permissions & Manifest Details ModalBottomSheet
    val inspectedExt = detailsExtId?.let { id -> runtime.extensions.firstOrNull { it.id == id } }
    if (inspectedExt != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailsExtId = null },
            sheetState = sheetState,
            containerColor = BrowserPureWhite
        ) {
            ExtensionDetailsSheetContent(
                ext = inspectedExt,
                activePageUrl = activePageUrl,
                onTogglePermission = { perm, granted ->
                    runtime.togglePermission(inspectedExt.id, perm, granted)
                },
                onReloadPageWithExt = {
                    detailsExtId = null
                    onReloadActiveTab()
                    onBack()
                },
                onClose = { detailsExtId = null }
            )
        }
    }

    // Uninstall Confirmation Dialog
    pendingUninstallExt?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingUninstallExt = null },
            containerColor = BrowserPureWhite,
            title = {
                Text(
                    text = "Remove ${target.name}?",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = ExtInkPrimary
                )
            },
            text = {
                Text(
                    text = "This removes its extracted files, DNR rulesets, and stored chrome.storage data from Gravity Browser.",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = ExtInkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        runtime.uninstallExtension(target.id)
                        pendingUninstallExt = null
                        onShowToast("Removed ${target.name}")
                    }
                ) {
                    Text("Remove", color = ExtDangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUninstallExt = null }) {
                    Text("Cancel", color = ExtInkSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuntimeTelemetryCard(
    installedCount: Int,
    activeCount: Int,
    loadedRules: Int,
    blockedCount: Long
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BrowserPureWhite,
        border = BorderStroke(1.dp, ExtCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetricCell(label = "Installed", value = installedCount.toString())
                MetricCell(label = "Active", value = activeCount.toString())
                MetricCell(label = "DNR Rules", value = loadedRules.toString())
                MetricCell(label = "Blocked", value = blockedCount.toString())
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.6.dp, color = ExtCardBorder)
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "CRX3 / CRX2 / ZIP",
                    "chrome.storage",
                    "declarativeNetRequest",
                    "content_scripts",
                    "chrome.tabs",
                    "chrome.downloads",
                    "chrome.action"
                ).forEach { chip ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ExtPillBg
                    ) {
                        Text(
                            text = chip,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = ExtAccentIndigo,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = ExtInkPrimary
        )
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 11.5.sp,
            color = ExtInkSecondary
        )
    }
}

@Composable
private fun EmptyExtensionsCard(
    isInstalling: Boolean,
    onInstallClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BrowserPureWhite,
        border = BorderStroke(1.dp, ExtCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ExtPillBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = BrowserAccentBlue,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "No extensions installed",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = ExtInkPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Load real Chrome .crx (CRX2/CRX3) or .zip extension packages — such as ad blockers with declarativeNetRequest rulesets, content-script tools, or download helpers.",
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = ExtInkSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onInstallClick,
                enabled = !isInstalling,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrowserAccentBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("extensions_empty_install_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Install .crx or .zip package",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun ExtensionCard(
    ext: InstalledExtension,
    iconFile: File?,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenPopup: () -> Unit,
    onOpenDetails: () -> Unit,
    onRequestRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BrowserPureWhite,
        border = BorderStroke(1.dp, ExtCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("extension_card_${ext.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Real extension icon
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExtPillBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconFile != null) {
                        AsyncImage(
                            model = iconFile,
                            contentDescription = ext.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = ext.name.take(1).uppercase(),
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = BrowserAccentBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ext.name,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = ExtInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (ext.badgeText.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ExtAccentIndigo
                            ) {
                                Text(
                                    text = ext.badgeText,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "v${ext.version}",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = ExtInkSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ExtPillBg
                        ) {
                            Text(
                                text = "MV${ext.manifestVersion}",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                color = ExtAccentIndigo,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (ext.signatureVerified) ExtVerifiedBg else ExtPillBg
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                if (ext.signatureVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = ExtVerifiedGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = if (ext.signatureVerified) {
                                        "${ext.packageFormat.label} Verified"
                                    } else {
                                        ext.packageFormat.label
                                    },
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    color = if (ext.signatureVerified) ExtVerifiedGreen else ExtInkSecondary
                                )
                            }
                        }
                    }

                    if (ext.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ext.description,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = ExtInkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = ext.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrowserAccentBlue
                    ),
                    modifier = Modifier.testTag("extension_toggle_${ext.id}")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${ext.contentScripts.size} content scripts • ${ext.loadedDnrRuleCount} DNR rules • ${ext.blockedRequestCount} blocked",
                fontFamily = InterFontFamily,
                fontSize = 11.5.sp,
                color = ExtInkSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.6.dp, color = ExtCardBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ext.hasPopup && ext.enabled) {
                    Button(
                        onClick = onOpenPopup,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrowserAccentBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("extension_popup_${ext.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Popup", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }

                OutlinedButton(
                    onClick = onOpenDetails,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ExtCardBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("extension_details_${ext.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = ExtInkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Details & Permissions",
                        color = ExtInkPrimary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onRequestRemove,
                    modifier = Modifier
                        .testTag("extension_remove_${ext.id}")
                        .semantics { contentDescription = "Remove ${ext.name}" }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = ExtDangerRed,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ExtensionPopupDialog(
    ext: InstalledExtension,
    iconFile: File?,
    runtime: GravityExtensionRuntime,
    onDismiss: () -> Unit
) {
    val popupPath = ext.action.defaultPopup?.trimStart('/') ?: return
    val popupUrl = "chrome-extension://${ext.id}/$popupPath"
    var popupWebView by remember(ext.id) { mutableStateOf<WebView?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BrowserPureWhite,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(min = 360.dp, max = 580.dp)
                .testTag("extension_popup_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (iconFile != null) {
                        AsyncImage(
                            model = iconFile,
                            contentDescription = ext.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ext.action.defaultTitle?.takeIf { it.isNotBlank() } ?: ext.name,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = ExtInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = popupPath,
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = ExtInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { popupWebView?.reload() },
                        modifier = Modifier.semantics { contentDescription = "Reload extension popup" }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = ExtInkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .testTag("extension_popup_close")
                            .semantics { contentDescription = "Close extension popup" }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = ExtInkPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 0.7.dp, color = ExtCardBorder)

                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        val (popupBridge, popupToken) = runtime.createPopupBridge(ext.id)
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                            }
                            addJavascriptInterface(
                                popupBridge,
                                "__gravityExtPopupBridge"
                            )
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return true
                                    val isOwnExtensionOrigin = uri.scheme.equals("chrome-extension", ignoreCase = true) &&
                                        uri.host.equals(ext.id, ignoreCase = true)
                                    // Never allow a privileged extension popup WebView to navigate to untrusted web origins
                                    return !isOwnExtensionOrigin
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val uri = request?.url ?: return null
                                    if (uri.scheme.equals("chrome-extension", ignoreCase = true) &&
                                        uri.host.equals(ext.id, ignoreCase = true)
                                    ) {
                                        val relPath = uri.path.orEmpty()
                                        return runtime.serveExtensionResource(ext.id, relPath, popupToken)
                                    }
                                    return null
                                }
                            }
                            popupWebView = this
                            loadUrl(popupUrl)
                        }
                    },
                    onRelease = { view ->
                        view.stopLoading()
                        view.destroy()
                    }
                )
            }
        }
    }
}

@Composable
private fun ExtensionDetailsSheetContent(
    ext: InstalledExtension,
    activePageUrl: String?,
    onTogglePermission: (permission: String, granted: Boolean) -> Unit,
    onReloadPageWithExt: () -> Unit,
    onClose: () -> Unit
) {
    val allPermissions = remember(ext.id, ext.permissions, ext.hostPermissions) {
        (ext.permissions + ext.hostPermissions).distinct().map {
            ExtensionManifestParser.describePermission(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ext.name,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = ExtInkPrimary
                )
                Text(
                    text = "ID: ${ext.id}",
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    color = ExtInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.semantics { contentDescription = "Close details" }
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = ExtInkSecondary)
            }
        }

        if (ext.verificationNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (ext.signatureVerified) ExtVerifiedBg else ExtPillBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (ext.signatureVerified) ExtVerifiedGreen else ExtAccentIndigo,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ext.verificationNote,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = if (ext.signatureVerified) ExtVerifiedGreen else ExtInkPrimary
                    )
                }
            }
        }

        if (!activePageUrl.isNullOrBlank() &&
            (activePageUrl.startsWith("http://") || activePageUrl.startsWith("https://")) &&
            ext.enabled
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onReloadPageWithExt,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrowserAccentBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reload active tab with this extension")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Permissions (${allPermissions.size})",
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = ExtInkPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (allPermissions.isEmpty()) {
            Text(
                text = "This extension requests no special permissions.",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = ExtInkSecondary
            )
        } else {
            allPermissions.forEach { info ->
                val granted = ext.grantedPermissions.contains(info.name)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTogglePermission(info.name, !granted) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.label,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = ExtInkPrimary
                        )
                        Text(
                            text = info.description,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = ExtInkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = granted,
                        onCheckedChange = { onTogglePermission(info.name, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = BrowserAccentBlue
                        )
                    )
                }
            }
        }

        if (ext.contentScripts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Content Scripts (${ext.contentScripts.size})",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = ExtInkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            ext.contentScripts.forEachIndexed { idx, cs ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ExtPillBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "#${idx + 1} • ${cs.runAt.raw}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = ExtAccentIndigo
                        )
                        Text(
                            text = "Matches: ${cs.matches.joinToString(", ")}",
                            fontSize = 11.5.sp,
                            color = ExtInkPrimary
                        )
                        if (cs.jsFiles.isNotEmpty() || cs.cssFiles.isNotEmpty()) {
                            Text(
                                text = "Files: ${(cs.cssFiles + cs.jsFiles).joinToString(", ")}",
                                fontSize = 11.sp,
                                color = ExtInkSecondary
                            )
                        }
                    }
                }
            }
        }

        if (ext.dnrRuleResources.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Declarative Net Request Rulesets (${ext.loadedDnrRuleCount} active rules)",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = ExtInkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            ext.dnrRuleResources.forEach { res ->
                Text(
                    text = "• ${res.id} (${res.path}) — ${if (res.enabled) "enabled" else "disabled"}",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = ExtInkSecondary,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
