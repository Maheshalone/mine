package com.gravity.browser.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

private val PagesIndigoBg = Color(0xFF5B6BF5)
private val OthersSlateBg = Color(0xFF93A5C0)
private val PagesTextPrimary = Color(0xFF111111)
private val PagesTextSecondary = Color(0xFF91969F)
private val PagesDeleteRed = Color(0xFFD93025)

// =========================================================================
// 1. FILE MANAGER -> PAGES SCREEN (Matches Image 1)
// =========================================================================

@Composable
fun FileManagerPagesScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pageFiles by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var menuExpandedFileId by remember { mutableStateOf<String?>(null) }
    var activeReaderFile by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var activeReaderHtml by remember { mutableStateOf<String?>(null) }
    var isLoadingHtml by remember { mutableStateOf(false) }

    var renameTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var deleteTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }

    fun reloadPages() {
        scope.launch {
            isLoading = true
            pageFiles = toolsRepo.scanAllDevicePages()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadPages()
    }

    LaunchedEffect(activeReaderFile) {
        val target = activeReaderFile
        if (target != null) {
            isLoadingHtml = true
            activeReaderHtml = toolsRepo.readTextPreview(target.uri, maxBytes = 512 * 1024)
            isLoadingHtml = false
        } else {
            activeReaderHtml = null
        }
    }

    val connectFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            toolsRepo.persistMediaFolder(treeUri)
            reloadPages()
            onRefreshStorage()
            onShowToast("Folder connected")
        }
    }

    val pickPagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importPagesUris(uris)
            reloadPages()
            onRefreshStorage()
            onShowToast("Added ${uris.size} web page${if (uris.size == 1) "" else "s"}")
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
                reloadPages()
                onRefreshStorage()
                onShowToast(if (moved) "Moved ${fileToMove.name}" else "Could not move ${fileToMove.name}")
            }
        }
    }

    BackHandler {
        when {
            activeReaderFile != null -> activeReaderFile = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val filteredPages = remember(pageFiles, searchQuery) {
        if (searchQuery.isBlank()) pageFiles
        else pageFiles.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    fun sharePage(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share page")) }
            .onFailure { onShowToast("No app available to share") }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .testTag("file_manager_pages_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MediaTopBar(
                title = "Pages",
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                searchPlaceholder = "Search HTML pages...",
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
                            Text("Connect folder", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = PagesTextPrimary)
                        },
                        onClick = {
                            showOverflowMenu = false
                            connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text("Pick web pages", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = PagesTextPrimary)
                        },
                        onClick = {
                            showOverflowMenu = false
                            pickPagesLauncher.launch(arrayOf("text/html", "application/xhtml+xml", "*/*"))
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text("Refresh", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = PagesTextPrimary)
                        },
                        onClick = {
                            showOverflowMenu = false
                            reloadPages()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text("Feedback", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = Color(0xFF4B5058))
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
                        CircularProgressIndicator(color = PagesIndigoBg, strokeWidth = 2.5.dp)
                    }
                }

                filteredPages.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        MediaEmptyFolderState(
                            title = if (searchQuery.isNotBlank()) "No matching pages" else "No saved HTML pages",
                            subtitle = if (searchQuery.isNotBlank()) {
                                "Try a different search keyword."
                            } else {
                                "Connect your Downloads or web project folder, or pick HTML files to read and manage them here."
                            },
                            primaryLabel = "Connect Downloads folder",
                            secondaryLabel = "Pick HTML pages",
                            accentColor = PagesIndigoBg,
                            onPrimaryClick = {
                                connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                            },
                            onSecondaryClick = {
                                pickPagesLauncher.launch(arrayOf("text/html", "application/xhtml+xml", "*/*"))
                            }
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("pages_html_list"),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
                    ) {
                        items(filteredPages, key = { it.id }) { file ->
                            FileManagerItemRow(
                                file = file,
                                menuExpanded = menuExpandedFileId == file.id,
                                onRowClick = { activeReaderFile = file },
                                onMoreClick = { menuExpandedFileId = file.id },
                                onDismissMenu = { menuExpandedFileId = null },
                                onShare = {
                                    menuExpandedFileId = null
                                    sharePage(file)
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
                                leadingIcon = { PagePlanetTileIcon(size = 46.dp) }
                            )
                        }
                    }
                }
            }
        }

        // Native offline HTML Page Reader Overlay
        activeReaderFile?.let { file ->
            HtmlPageViewerOverlay(
                file = file,
                htmlContent = activeReaderHtml,
                isLoading = isLoadingHtml,
                onClose = { activeReaderFile = null },
                onShare = { sharePage(file) }
            )
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color.White,
            title = { Text("Rename page", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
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
                        val ext = target.name.substringAfterLast('.', "html")
                        val fullName = if (clean.endsWith(".$ext", ignoreCase = true)) clean else "$clean.$ext"
                        scope.launch {
                            val renamed = toolsRepo.renameFile(target.uri, target.isLocalFile, fullName)
                            reloadPages()
                            onRefreshStorage()
                            onShowToast(if (renamed != null) "Renamed to $fullName" else "Could not rename file")
                        }
                    }
                }) {
                    Text("Save", color = PagesIndigoBg, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = { Text("Delete page?", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Permanently remove \"${target.name}\" (${ToolsStorageRepository.formatBytesExact(target.sizeBytes)})?",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = PagesTextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        toolsRepo.removeImportedDocumentUri(target.uri)
                        reloadPages()
                        onRefreshStorage()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Removed ${target.name}")
                    }
                }) {
                    Text("Delete", color = PagesDeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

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

@Composable
private fun HtmlPageViewerOverlay(
    file: ScannedWhatsAppFile,
    htmlContent: String?,
    isLoading: Boolean,
    onClose: () -> Unit,
    onShare: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .testTag("html_page_viewer_overlay")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("html_viewer_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Close page viewer",
                    tint = PagesTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = PagesTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ToolsStorageRepository.formatBytesExact(file.sizeBytes),
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = PagesTextSecondary
                )
            }
            IconButton(onClick = onShare, modifier = Modifier.testTag("html_viewer_share")) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share HTML page",
                    tint = PagesTextPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        HorizontalDivider(color = Color(0xFFECEEF2))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PagesIndigoBg, strokeWidth = 2.5.dp)
                }
            }

            htmlContent.isNullOrEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Unable to render HTML preview for this file.",
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        color = PagesTextSecondary
                    )
                }
            }

            else -> {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            webViewClient = WebViewClient()
                            loadDataWithBaseURL(
                                "https://localhost.local/",
                                htmlContent,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(
                            "https://localhost.local/",
                            htmlContent,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

// =========================================================================
// 2. FILE MANAGER -> OTHERS SCREEN (Matches Image 2)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerOthersScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var otherFiles by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var menuExpandedFileId by remember { mutableStateOf<String?>(null) }
    var inspectOtherFile by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var inspectTextContent by remember { mutableStateOf<String?>(null) }
    var isLoadingPreview by remember { mutableStateOf(false) }

    var renameTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var deleteTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }

    fun reloadOthers() {
        scope.launch {
            isLoading = true
            otherFiles = toolsRepo.scanAllDeviceOthers()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadOthers()
    }

    LaunchedEffect(inspectOtherFile) {
        val target = inspectOtherFile
        if (target != null) {
            isLoadingPreview = true
            inspectTextContent = toolsRepo.readTextPreview(target.uri, maxBytes = 64 * 1024)
            isLoadingPreview = false
        } else {
            inspectTextContent = null
        }
    }

    val connectFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            toolsRepo.persistMediaFolder(treeUri)
            reloadOthers()
            onRefreshStorage()
            onShowToast("Folder connected")
        }
    }

    val pickOthersLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importOthersUris(uris)
            reloadOthers()
            onRefreshStorage()
            onShowToast("Added ${uris.size} file${if (uris.size == 1) "" else "s"}")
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
                reloadOthers()
                onRefreshStorage()
                onShowToast(if (moved) "Moved ${fileToMove.name}" else "Could not move ${fileToMove.name}")
            }
        }
    }

    BackHandler {
        when {
            inspectOtherFile != null -> inspectOtherFile = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val filteredOthers = remember(otherFiles, searchQuery) {
        if (searchQuery.isBlank()) otherFiles
        else otherFiles.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    fun shareFile(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share file")) }
            .onFailure { onShowToast("No app available to share") }
    }

    fun openExternal(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.uri, file.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { onShowToast("No external app found for ${file.name}") }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .testTag("file_manager_others_screen")
    ) {
        MediaTopBar(
            title = "Others",
            searchOpen = searchOpen,
            searchQuery = searchQuery,
            searchPlaceholder = "Search XML, JSON, config files...",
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
                        Text("Connect folder", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = PagesTextPrimary)
                    },
                    onClick = {
                        showOverflowMenu = false
                        connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text("Pick files", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = PagesTextPrimary)
                    },
                    onClick = {
                        showOverflowMenu = false
                        pickOthersLauncher.launch(arrayOf("*/*"))
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text("Refresh", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = PagesTextPrimary)
                    },
                    onClick = {
                        showOverflowMenu = false
                        reloadOthers()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text("Feedback", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = Color(0xFF4B5058))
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
                    CircularProgressIndicator(color = OthersSlateBg, strokeWidth = 2.5.dp)
                }
            }

            filteredOthers.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    MediaEmptyFolderState(
                        title = if (searchQuery.isNotBlank()) "No matching files" else "No other files found",
                        subtitle = if (searchQuery.isNotBlank()) {
                            "Try a different search keyword."
                        } else {
                            "Connect a folder or pick XML, JSON, logs, or other files to view and manage them here."
                        },
                        primaryLabel = "Connect Downloads folder",
                        secondaryLabel = "Pick files",
                        accentColor = OthersSlateBg,
                        onPrimaryClick = {
                            connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        },
                        onSecondaryClick = {
                            pickOthersLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("others_files_list"),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
                ) {
                    items(filteredOthers, key = { it.id }) { file ->
                        FileManagerItemRow(
                            file = file,
                            menuExpanded = menuExpandedFileId == file.id,
                            onRowClick = { inspectOtherFile = file },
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
                            leadingIcon = { OtherDocumentTileIcon(size = 46.dp) }
                        )
                    }
                }
            }
        }
    }

    // Native Text / XML / JSON / Binary File Inspector Sheet
    inspectOtherFile?.let { file ->
        ModalBottomSheet(
            onDismissRequest = { inspectOtherFile = null },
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
                    OtherDocumentTileIcon(size = 42.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.5.sp,
                            color = PagesTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${ToolsStorageRepository.formatBytesExact(file.sizeBytes)}  •  ${formatFileListDate(file.lastModifiedMs)}",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = PagesTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFF0F1F4))

                when {
                    isLoadingPreview -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = OthersSlateBg, strokeWidth = 2.5.dp)
                        }
                    }

                    inspectTextContent != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .heightIn(min = 120.dp, max = 300.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF6F7FA))
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = inspectTextContent!!.ifEmpty { "(Empty file)" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFF1F242D)
                            )
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Binary file (${file.mimeType.ifBlank { "application/octet-stream" }}). Open with a compatible app or share.",
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                color = PagesTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!inspectTextContent.isNullOrEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText(file.name, inspectTextContent))
                                onShowToast("Copied text to clipboard")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", fontFamily = InterFontFamily, fontWeight = FontWeight.Medium)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                inspectOtherFile = null
                                shareFile(file)
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", fontFamily = InterFontFamily, fontWeight = FontWeight.Medium)
                        }
                    }

                    Button(
                        onClick = {
                            inspectOtherFile = null
                            openExternal(file)
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4252E8)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open with", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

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
                        val ext = target.name.substringAfterLast('.', "")
                        val fullName = if (ext.isBlank() || clean.endsWith(".$ext", ignoreCase = true)) clean else "$clean.$ext"
                        scope.launch {
                            val renamed = toolsRepo.renameFile(target.uri, target.isLocalFile, fullName)
                            reloadOthers()
                            onRefreshStorage()
                            onShowToast(if (renamed != null) "Renamed to $fullName" else "Could not rename file")
                        }
                    }
                }) {
                    Text("Save", color = Color(0xFF4252E8), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = { Text("Delete file?", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Permanently remove \"${target.name}\" (${ToolsStorageRepository.formatBytesExact(target.sizeBytes)})?",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = PagesTextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        toolsRepo.removeImportedDocumentUri(target.uri)
                        reloadOthers()
                        onRefreshStorage()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Removed ${target.name}")
                    }
                }) {
                    Text("Delete", color = PagesDeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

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
// CUSTOM TILE ICONS MATCHING IMAGES 1 & 2
// =========================================================================

@Composable
internal fun PagePlanetTileIcon(size: Dp = 46.dp) {
    // Periwinkle-indigo rounded square with tilted white ringed planet (exact match to Image 1)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(PagesIndigoBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = w * 0.255f

            // Main planet sphere
            drawCircle(
                color = Color.White,
                radius = radius,
                center = Offset(cx, cy)
            )

            // Diagonal indigo band + lower-right white crescent ring matching the browser planet emblem
            rotate(degrees = -34f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = PagesIndigoBg,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.34f, cy - h * 0.10f),
                    size = Size(w * 0.68f, h * 0.24f),
                    style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White,
                    startAngle = 5f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.34f, cy - h * 0.07f),
                    size = Size(w * 0.68f, h * 0.24f),
                    style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
internal fun OtherDocumentTileIcon(size: Dp = 46.dp) {
    // Cool slate-blue-grey rounded square with crisp white folded-corner document (exact match to Image 2)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(OthersSlateBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val left = w * 0.28f
            val right = w * 0.72f
            val top = h * 0.21f
            val bottom = h * 0.79f
            val fold = w * 0.16f

            val docPath = Path().apply {
                moveTo(left, top)
                lineTo(right - fold, top)
                lineTo(right, top + fold)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            drawPath(path = docPath, color = Color.White)

            // Subtle slate crease triangle on top-right folded corner
            val creasePath = Path().apply {
                moveTo(right - fold, top)
                lineTo(right - fold, top + fold)
                lineTo(right, top + fold)
                close()
            }
            drawPath(path = creasePath, color = Color(0xFFD6DFEA))
        }
    }
}
