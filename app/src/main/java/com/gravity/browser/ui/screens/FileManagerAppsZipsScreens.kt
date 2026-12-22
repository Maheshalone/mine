package com.gravity.browser.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.data.ApkArchiveSummary
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.ZipEntrySummary
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FileTextPrimary = Color(0xFF111111)
private val FileTextSecondary = Color(0xFF91969F)
private val ApkOutlineBorder = Color(0xFFE6E8EC)
private val ZipAmberBg = Color(0xFFF6A71B)
private val AppsAccentGreen = Color(0xFF34A853)
private val DeleteRed = Color(0xFFD93025)

private object ApkSummaryCache {
    private val cache = LruCache<String, ApkArchiveSummary>(48)
    fun get(key: String): ApkArchiveSummary? = cache.get(key)
    fun put(key: String, value: ApkArchiveSummary) {
        cache.put(key, value)
    }
}

internal fun formatFileListDate(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    val fmt = SimpleDateFormat("d MMM yyyy", Locale.US)
    return fmt.format(Date(timestampMs))
}

@Composable
private fun rememberApkSummary(
    file: ScannedWhatsAppFile,
    toolsRepo: ToolsStorageRepository
): ApkArchiveSummary? {
    val cacheKey = "${file.uri}_${file.sizeBytes}_${file.lastModifiedMs}"
    val cached = ApkSummaryCache.get(cacheKey)
    val state by produceState(initialValue = cached, key1 = cacheKey) {
        if (value == null) {
            val loaded = toolsRepo.inspectApkArchiveInfo(file.uri, file.isLocalFile)
            ApkSummaryCache.put(cacheKey, loaded)
            value = loaded
        }
    }
    return state
}

// =========================================================================
// 1. FILE MANAGER -> APPS (APKs) SCREEN (Matches Images 1 & 2)
// =========================================================================

@Composable
fun FileManagerAppsScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apkFiles by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var menuExpandedFileId by remember { mutableStateOf<String?>(null) }
    var inspectApkFile by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var deleteTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }

    fun reloadApks() {
        scope.launch {
            isLoading = true
            apkFiles = toolsRepo.scanAllDeviceApks()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadApks()
    }

    val connectFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            toolsRepo.persistMediaFolder(treeUri)
            reloadApks()
            onRefreshStorage()
            onShowToast("Folder connected")
        }
    }

    val pickApksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importDocumentUris(uris, isApk = true)
            reloadApks()
            onRefreshStorage()
            onShowToast("Added ${uris.size} APK file${if (uris.size == 1) "" else "s"}")
        }
    }

    val moveDestinationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { destTreeUri ->
        val fileToMove = moveTarget
        moveTarget = null
        if (destTreeUri != null && fileToMove != null) {
            scope.launch {
                val moved = toolsRepo.moveFileToTreeFolder(fileToMove, destTreeUri)
                reloadApks()
                onRefreshStorage()
                onShowToast(
                    if (moved) "Moved ${fileToMove.name}"
                    else "Could not move ${fileToMove.name}"
                )
            }
        }
    }

    BackHandler {
        when {
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val filteredApks = remember(apkFiles, searchQuery) {
        if (searchQuery.isBlank()) apkFiles
        else apkFiles.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    fun shareFile(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share APK")) }
            .onFailure { onShowToast("No app available to share") }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .testTag("file_manager_apps_screen")
    ) {
        MediaTopBar(
            title = "Apps",
            searchOpen = searchOpen,
            searchQuery = searchQuery,
            searchPlaceholder = "Search APKs...",
            onBack = onBack,
            onSearchOpen = { searchOpen = true },
            onSearchQueryChange = { searchQuery = it },
            onSearchClose = {
                searchOpen = false
                searchQuery = ""
            },
            showOverflowMenu = showOverflowMenu,
            onOverflowToggle = { showOverflowMenu = it },
            overflowContent = {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Connect folder",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = FileTextPrimary
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Pick APK files",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = FileTextPrimary
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        pickApksLauncher.launch(
                            arrayOf(
                                "application/vnd.android.package-archive",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Refresh",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = FileTextPrimary
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        reloadApks()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Feedback",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = Color(0xFF4B5058)
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        showFeedbackDialog = true
                    }
                )
            }
        )

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AppsAccentGreen, strokeWidth = 2.5.dp)
                }
            }

            filteredApks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    MediaEmptyFolderState(
                        title = if (searchQuery.isNotBlank()) "No matching APKs" else "No APK files found",
                        subtitle = if (searchQuery.isNotBlank()) {
                            "Try a different search keyword."
                        } else {
                            "Connect your Downloads folder or pick APK package files to view and manage them here."
                        },
                        primaryLabel = "Connect Downloads folder",
                        secondaryLabel = "Pick APK files",
                        accentColor = AppsAccentGreen,
                        onPrimaryClick = {
                            connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        },
                        onSecondaryClick = {
                            pickApksLauncher.launch(
                                arrayOf(
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        }
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("apps_apk_list"),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
                ) {
                    items(filteredApks, key = { it.id }) { file ->
                        val summary = rememberApkSummary(file = file, toolsRepo = toolsRepo)
                        FileManagerItemRow(
                            file = file,
                            menuExpanded = menuExpandedFileId == file.id,
                            onRowClick = { inspectApkFile = file },
                            onMoreClick = { menuExpandedFileId = file.id },
                            onDismissMenu = { menuExpandedFileId = null },
                            onShare = {
                                menuExpandedFileId = null
                                shareFile(file)
                            },
                            onRename = {
                                menuExpandedFileId = null
                                renameTarget = file
                                renameInput = file.name.substringBeforeLast('.')
                            },
                            onMoveTo = {
                                menuExpandedFileId = null
                                moveTarget = file
                                moveDestinationLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                            },
                            onDelete = {
                                menuExpandedFileId = null
                                deleteTarget = file
                            },
                            onDetails = {
                                menuExpandedFileId = null
                                detailsTarget = file
                            },
                            leadingIcon = {
                                ApkLeadingIconBox(summary = summary)
                            }
                        )
                    }
                }
            }
        }
    }

    // Native APK Inspector Dialog (Play-policy compliant — inspects metadata without installing)
    inspectApkFile?.let { file ->
        val summary = rememberApkSummary(file = file, toolsRepo = toolsRepo)
        AlertDialog(
            onDismissRequest = { inspectApkFile = null },
            containerColor = Color.White,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ApkLeadingIconBox(summary = summary, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary?.appLabel?.takeIf { it.isNotBlank() } ?: file.name.substringBeforeLast('.'),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = FileTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ToolsStorageRepository.formatBytesExact(file.sizeBytes),
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = FileTextSecondary
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "File: ${file.name}",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = FileTextPrimary
                    )
                    if (!summary?.packageName.isNullOrBlank()) {
                        Text(
                            text = "Package: ${summary?.packageName}",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = FileTextPrimary
                        )
                    }
                    if (!summary?.versionName.isNullOrBlank()) {
                        Text(
                            text = "Version: ${summary?.versionName}",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = FileTextPrimary
                        )
                    }
                    Text(
                        text = "Folder: ${file.relativePath.ifBlank { "Download" }}",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = FileTextPrimary
                    )
                    Text(
                        text = "Modified: ${formatFileListDate(file.lastModifiedMs)}",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = FileTextPrimary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        inspectApkFile = null
                        shareFile(file)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = AppsAccentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", color = AppsAccentGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectApkFile = null }) {
                    Text("Close", color = FileTextPrimary)
                }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color.White,
            title = { Text("Rename file", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("File name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameInput.trim()
                    renameTarget = null
                    if (clean.isNotEmpty()) {
                        val ext = target.name.substringAfterLast('.', "apk")
                        val fullName = if (clean.endsWith(".$ext", ignoreCase = true)) clean else "$clean.$ext"
                        scope.launch {
                            val renamed = toolsRepo.renameFile(target.uri, target.isLocalFile, fullName)
                            reloadApks()
                            onRefreshStorage()
                            onShowToast(if (renamed != null) "Renamed to $fullName" else "Could not rename file")
                        }
                    }
                }) {
                    Text("Save", color = AppsAccentGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = { Text("Delete APK?", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Permanently remove \"${target.name}\" (${ToolsStorageRepository.formatBytesExact(target.sizeBytes)})?",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = FileTextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        toolsRepo.removeImportedDocumentUri(target.uri)
                        reloadApks()
                        onRefreshStorage()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Removed ${target.name}")
                    }
                }) {
                    Text("Delete", color = DeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Details Dialog (with parsed APK package info)
    detailsTarget?.let { target ->
        val summary = rememberApkSummary(file = target, toolsRepo = toolsRepo)
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            containerColor = Color.White,
            title = { Text("File details", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${target.name}", fontFamily = InterFontFamily, fontSize = 14.sp)
                    if (!summary?.appLabel.isNullOrBlank()) {
                        Text("App name: ${summary?.appLabel}", fontFamily = InterFontFamily, fontSize = 14.sp)
                    }
                    if (!summary?.packageName.isNullOrBlank()) {
                        Text("Package: ${summary?.packageName}", fontFamily = InterFontFamily, fontSize = 14.sp)
                    }
                    if (!summary?.versionName.isNullOrBlank()) {
                        Text("Version: ${summary?.versionName}", fontFamily = InterFontFamily, fontSize = 14.sp)
                    }
                    Text("Size: ${ToolsStorageRepository.formatBytesExact(target.sizeBytes)}", fontFamily = InterFontFamily, fontSize = 14.sp)
                    Text("Folder: ${target.relativePath.ifBlank { "Download" }}", fontFamily = InterFontFamily, fontSize = 14.sp)
                    Text("Modified: ${formatFileListDate(target.lastModifiedMs)}", fontFamily = InterFontFamily, fontSize = 14.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsTarget = null }) { Text("OK") }
            }
        )
    }

    if (showFeedbackDialog) {
        MediaFeedbackDialog(
            text = feedbackText,
            onTextChange = { feedbackText = it },
            onDismiss = { showFeedbackDialog = false },
            onSubmit = {
                feedbackText = ""
                showFeedbackDialog = false
                onShowToast("Thank you for your feedback!")
            }
        )
    }
}

// =========================================================================
// 2. FILE MANAGER -> ZIPPED (ARCHIVES) SCREEN (Matches Images 3 & 4)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerZippedScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var zipFiles by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var menuExpandedFileId by remember { mutableStateOf<String?>(null) }
    var inspectZipFile by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var inspectEntries by remember { mutableStateOf<List<ZipEntrySummary>>(emptyList()) }
    var isLoadingEntries by remember { mutableStateOf(false) }
    var isExtracting by remember { mutableStateOf(false) }

    var renameTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var deleteTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }

    fun reloadZips() {
        scope.launch {
            isLoading = true
            zipFiles = toolsRepo.scanAllDeviceZips()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadZips()
    }

    LaunchedEffect(inspectZipFile) {
        val target = inspectZipFile
        if (target != null) {
            isLoadingEntries = true
            inspectEntries = toolsRepo.inspectZipEntries(target.uri)
            isLoadingEntries = false
        } else {
            inspectEntries = emptyList()
        }
    }

    val connectFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            toolsRepo.persistMediaFolder(treeUri)
            reloadZips()
            onRefreshStorage()
            onShowToast("Folder connected")
        }
    }

    val pickZipsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importDocumentUris(uris, isApk = false)
            reloadZips()
            onRefreshStorage()
            onShowToast("Added ${uris.size} archive${if (uris.size == 1) "" else "s"}")
        }
    }

    val moveDestinationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { destTreeUri ->
        val fileToMove = moveTarget
        moveTarget = null
        if (destTreeUri != null && fileToMove != null) {
            scope.launch {
                val moved = toolsRepo.moveFileToTreeFolder(fileToMove, destTreeUri)
                reloadZips()
                onRefreshStorage()
                onShowToast(
                    if (moved) "Moved ${fileToMove.name}"
                    else "Could not move ${fileToMove.name}"
                )
            }
        }
    }

    val extractDestinationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { destTreeUri ->
        val archive = inspectZipFile
        if (destTreeUri != null && archive != null) {
            scope.launch {
                isExtracting = true
                val extractedCount = toolsRepo.extractZipToTreeFolder(
                    zipUri = archive.uri,
                    destTreeUri = destTreeUri,
                    archiveName = archive.name
                )
                isExtracting = false
                if (extractedCount > 0) {
                    inspectZipFile = null
                    onRefreshStorage()
                    onShowToast("Extracted $extractedCount file${if (extractedCount == 1) "" else "s"}")
                } else {
                    onShowToast("Could not extract archive")
                }
            }
        }
    }

    BackHandler {
        when {
            inspectZipFile != null -> inspectZipFile = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val filteredZips = remember(zipFiles, searchQuery) {
        if (searchQuery.isBlank()) zipFiles
        else zipFiles.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    fun shareFile(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "application/zip" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share archive")) }
            .onFailure { onShowToast("No app available to share") }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .testTag("file_manager_zipped_screen")
    ) {
        MediaTopBar(
            title = "Zipped",
            searchOpen = searchOpen,
            searchQuery = searchQuery,
            searchPlaceholder = "Search zipped files...",
            onBack = onBack,
            onSearchOpen = { searchOpen = true },
            onSearchQueryChange = { searchQuery = it },
            onSearchClose = {
                searchOpen = false
                searchQuery = ""
            },
            showOverflowMenu = showOverflowMenu,
            onOverflowToggle = { showOverflowMenu = it },
            overflowContent = {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Connect folder",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = FileTextPrimary
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Pick zip files",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = FileTextPrimary
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        pickZipsLauncher.launch(
                            arrayOf(
                                "application/zip",
                                "application/x-zip-compressed",
                                "application/x-rar-compressed",
                                "application/x-7z-compressed",
                                "application/gzip",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Refresh",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = FileTextPrimary
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        reloadZips()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Feedback",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            color = Color(0xFF4B5058)
                        )
                    },
                    onClick = {
                        showOverflowMenu = false
                        showFeedbackDialog = true
                    }
                )
            }
        )

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ZipAmberBg, strokeWidth = 2.5.dp)
                }
            }

            filteredZips.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    MediaEmptyFolderState(
                        title = if (searchQuery.isNotBlank()) "No matching archives" else "No zipped files found",
                        subtitle = if (searchQuery.isNotBlank()) {
                            "Try a different search keyword."
                        } else {
                            "Connect your Downloads folder or pick ZIP archive files to inspect and extract them here."
                        },
                        primaryLabel = "Connect Downloads folder",
                        secondaryLabel = "Pick zip files",
                        accentColor = ZipAmberBg,
                        onPrimaryClick = {
                            connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        },
                        onSecondaryClick = {
                            pickZipsLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/x-zip-compressed",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        }
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("zipped_archive_list"),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
                ) {
                    items(filteredZips, key = { it.id }) { file ->
                        FileManagerItemRow(
                            file = file,
                            menuExpanded = menuExpandedFileId == file.id,
                            onRowClick = { inspectZipFile = file },
                            onMoreClick = { menuExpandedFileId = file.id },
                            onDismissMenu = { menuExpandedFileId = null },
                            onShare = {
                                menuExpandedFileId = null
                                shareFile(file)
                            },
                            onRename = {
                                menuExpandedFileId = null
                                renameTarget = file
                                renameInput = file.name.substringBeforeLast('.')
                            },
                            onMoveTo = {
                                menuExpandedFileId = null
                                moveTarget = file
                                moveDestinationLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                            },
                            onDelete = {
                                menuExpandedFileId = null
                                deleteTarget = file
                            },
                            onDetails = {
                                menuExpandedFileId = null
                                detailsTarget = file
                            },
                            leadingIcon = {
                                ZipAmberTileIcon(size = 46.dp)
                            }
                        )
                    }
                }
            }
        }
    }

    // Native ZIP Contents Inspector & Extractor Bottom Sheet
    inspectZipFile?.let { archive ->
        ModalBottomSheet(
            onDismissRequest = { if (!isExtracting) inspectZipFile = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZipAmberTileIcon(size = 42.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = archive.name,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.5.sp,
                            color = FileTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val countLabel = if (isLoadingEntries) {
                            "Reading archive..."
                        } else {
                            val filesOnly = inspectEntries.count { !it.isDirectory }
                            "${ToolsStorageRepository.formatBytesExact(archive.sizeBytes)}  •  $filesOnly file${if (filesOnly == 1) "" else "s"}"
                        }
                        Text(
                            text = countLabel,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = FileTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFF0F1F4))

                when {
                    isLoadingEntries -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ZipAmberBg, strokeWidth = 2.5.dp)
                        }
                    }

                    inspectEntries.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (archive.name.endsWith(".zip", ignoreCase = true)) {
                                    "Archive is empty or password-protected."
                                } else {
                                    "Preview & extraction supports .zip archives. Use Share to open other archive formats."
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                color = FileTextSecondary
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(inspectEntries, key = { it.path }) { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (entry.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = if (entry.isDirectory) ZipAmberBg else Color(0xFF6B7280),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = entry.path,
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        color = FileTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!entry.isDirectory && entry.sizeBytes > 0L) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = ToolsStorageRepository.formatBytesExact(entry.sizeBytes),
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.5.sp,
                                            color = FileTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val canExtract = archive.name.endsWith(".zip", ignoreCase = true) && inspectEntries.isNotEmpty()
                Button(
                    onClick = {
                        if (canExtract) {
                            extractDestinationLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        } else {
                            shareFile(archive)
                        }
                    },
                    enabled = !isExtracting && !isLoadingEntries,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = ZipAmberBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("zip_extract_button")
                ) {
                    if (isExtracting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Extracting...", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = if (canExtract) Icons.Rounded.Unarchive else Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (canExtract) "Extract to folder..." else "Share archive",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color.White,
            title = { Text("Rename archive", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("File name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameInput.trim()
                    renameTarget = null
                    if (clean.isNotEmpty()) {
                        val ext = target.name.substringAfterLast('.', "zip")
                        val fullName = if (clean.endsWith(".$ext", ignoreCase = true)) clean else "$clean.$ext"
                        scope.launch {
                            val renamed = toolsRepo.renameFile(target.uri, target.isLocalFile, fullName)
                            reloadZips()
                            onRefreshStorage()
                            onShowToast(if (renamed != null) "Renamed to $fullName" else "Could not rename file")
                        }
                    }
                }) {
                    Text("Save", color = ZipAmberBg, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = { Text("Delete archive?", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Permanently remove \"${target.name}\" (${ToolsStorageRepository.formatBytesExact(target.sizeBytes)})?",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = FileTextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        toolsRepo.removeImportedDocumentUri(target.uri)
                        reloadZips()
                        onRefreshStorage()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Removed ${target.name}")
                    }
                }) {
                    Text("Delete", color = DeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Details Dialog
    detailsTarget?.let { target ->
        MediaDetailsDialog(file = target, onDismiss = { detailsTarget = null })
    }

    if (showFeedbackDialog) {
        MediaFeedbackDialog(
            text = feedbackText,
            onTextChange = { feedbackText = it },
            onDismiss = { showFeedbackDialog = false },
            onSubmit = {
                feedbackText = ""
                showFeedbackDialog = false
                onShowToast("Thank you for your feedback!")
            }
        )
    }
}

// =========================================================================
// SHARED LIST ROW & EXACT FLOATING 5-ITEM POPUP MENU (Images 1, 2, 3, 4)
// =========================================================================

@Composable
internal fun FileManagerItemRow(
    file: ScannedWhatsAppFile,
    menuExpanded: Boolean,
    onRowClick: () -> Unit,
    onMoreClick: () -> Unit,
    onDismissMenu: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMoveTo: () -> Unit,
    onDelete: () -> Unit,
    onDetails: () -> Unit,
    leadingIcon: @Composable () -> Unit
) {
    val sizeText = ToolsStorageRepository.formatBytesExact(file.sizeBytes)
    val dateText = formatFileListDate(file.lastModifiedMs)
    val subtitle = if (dateText.isNotEmpty()) "$sizeText  $dateText" else sizeText

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onRowClick)
            .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
            .testTag("file_row_${file.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingIcon()
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = file.name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                color = FileTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                color = FileTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Box {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("file_more_${file.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "File options for ${file.name}",
                    tint = Color(0xFF22262C),
                    modifier = Modifier.size(22.dp)
                )
            }

            // Floating white rounded 5-item popup menu matching Images 2 & 4
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = onDismissMenu,
                offset = DpOffset(x = (-10).dp, y = 4.dp),
                containerColor = Color.White,
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .widthIn(min = 166.dp)
                    .padding(vertical = 4.dp)
                    .testTag("file_options_menu")
            ) {
                PopupActionMenuItem(label = "Share", onClick = onShare, testTag = "menu_share")
                PopupActionMenuItem(label = "Rename", onClick = onRename, testTag = "menu_rename")
                PopupActionMenuItem(label = "Move to", onClick = onMoveTo, testTag = "menu_move_to")
                PopupActionMenuItem(label = "Delete", onClick = onDelete, testTag = "menu_delete")
                PopupActionMenuItem(label = "Details", onClick = onDetails, testTag = "menu_details")
            }
        }
    }
}

@Composable
private fun PopupActionMenuItem(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                color = FileTextPrimary
            )
        },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
        modifier = Modifier
            .heightIn(min = 50.dp)
            .testTag(testTag)
    )
}

@Composable
private fun ApkLeadingIconBox(
    summary: ApkArchiveSummary?,
    size: Dp = 46.dp
) {
    val bmp = summary?.iconBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = summary.appLabel ?: "APK icon",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        // Matches Image 1's clean white rounded square with thin light-grey border
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, ApkOutlineBorder, RoundedCornerShape(12.dp))
        )
    }
}

@Composable
private fun ZipAmberTileIcon(size: Dp = 46.dp) {
    // Exact warm amber-yellow rounded square with centered white zipper teeth & pull handle (Images 3 & 4)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(ZipAmberBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f

            // Alternating zipper teeth down upper-to-middle center
            val toothW = w * 0.105f
            val toothH = h * 0.068f
            val startY = h * 0.16f
            val stepY = h * 0.082f

            for (i in 0 until 5) {
                val y = startY + i * stepY
                val isLeft = (i % 2 == 0)
                val x = if (isLeft) cx - toothW else cx
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(x, y),
                    size = Size(toothW, toothH),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }

            // Zipper slider body & pull handle below teeth
            val sliderW = w * 0.22f
            val sliderH = h * 0.25f
            val sliderTop = startY + 5 * stepY + h * 0.015f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - sliderW / 2f, sliderTop),
                size = Size(sliderW, sliderH),
                cornerRadius = CornerRadius(sliderW * 0.28f, sliderW * 0.28f)
            )

            // Inner amber cutout hole inside the zipper pull
            val holeW = sliderW * 0.44f
            val holeH = sliderH * 0.34f
            drawRoundRect(
                color = ZipAmberBg,
                topLeft = Offset(cx - holeW / 2f, sliderTop + sliderH * 0.42f),
                size = Size(holeW, holeH),
                cornerRadius = CornerRadius(holeW * 0.35f, holeW * 0.35f)
            )
        }
    }
}
