package com.gravity.browser.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsFileCategory
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.ToolsStorageSnapshot
import com.gravity.browser.ui.components.ToolsAppsAndroidIcon
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.components.ToolsDocumentsIcon
import com.gravity.browser.ui.components.ToolsImagesIcon
import com.gravity.browser.ui.components.ToolsMusicIcon
import com.gravity.browser.ui.components.ToolsOthersDocIcon
import com.gravity.browser.ui.components.ToolsVideosIcon
import com.gravity.browser.ui.components.ToolsZipsIcon
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class RecentSortOrder(val label: String) {
    NEWEST("Sort by newest"),
    NAME("Sort by name"),
    SIZE("Sort by size")
}

private data class RecentFileEntry(
    val id: String,
    val name: String,
    val folderPath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val uri: Uri? = null,
    val isLocalFile: Boolean = false,
    val backedByFile: ScannedWhatsAppFile? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerRecentScreen(
    snapshot: ToolsStorageSnapshot,
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onPlayAudio: (Uri, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isSearchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showTopOverflow by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(RecentSortOrder.NEWEST) }

    var activeRowMenuId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<RecentFileEntry?>(null) }
    var moveTarget by remember { mutableStateOf<RecentFileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<RecentFileEntry?>(null) }
    var detailsTarget by remember { mutableStateOf<RecentFileEntry?>(null) }

    val entries = remember { mutableStateListOf<RecentFileEntry>() }
    var hasLoadedOnce by remember { mutableStateOf(false) }

    suspend fun reloadEntries() {
        val localFiles = toolsRepo.loadLocalRecentFiles()
        val combined = (snapshot.whatsAppFiles + localFiles)
            .distinctBy { it.uri.toString() }
            .sortedByDescending { it.lastModifiedMs }

        entries.clear()
        combined.forEach { file ->
            entries.add(
                RecentFileEntry(
                    id = file.id,
                    name = file.name,
                    folderPath = if (file.relativePath.isBlank()) "Internal storage" else "Internal storage/${file.relativePath}",
                    mimeType = file.mimeType,
                    sizeBytes = file.sizeBytes,
                    lastModifiedMs = file.lastModifiedMs,
                    uri = file.uri,
                    isLocalFile = file.isLocalFile,
                    backedByFile = file
                )
            )
        }
        hasLoadedOnce = true
    }

    LaunchedEffect(snapshot.whatsAppFiles, snapshot.downloadsCount) {
        reloadEntries()
    }

    val connectFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            toolsRepo.persistMediaFolder(treeUri)
            onRefreshStorage()
            scope.launch { reloadEntries() }
            Toast.makeText(context, "Folder connected", Toast.LENGTH_SHORT).show()
        }
    }

    val addFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            toolsRepo.importOthersUris(listOf(uri))
            onRefreshStorage()
            scope.launch {
                reloadEntries()
                Toast.makeText(context, "Added file to Recent", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val moveFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val target = moveTarget
        moveTarget = null
        val backed = target?.backedByFile
        if (treeUri != null && backed != null) {
            scope.launch {
                val moved = toolsRepo.moveFileToTreeFolder(backed, treeUri)
                onRefreshStorage()
                reloadEntries()
                Toast.makeText(
                    context,
                    if (moved) "Moved ${backed.name}" else "Could not move ${backed.name}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val openEntry: (RecentFileEntry) -> Unit = { item ->
        val uri = item.uri
        if (uri != null) {
            if (item.mimeType.startsWith("audio/") || item.name.lowercase(Locale.ROOT).endsWith(".m4a") || item.name.lowercase(Locale.ROOT).endsWith(".mp3")) {
                onPlayAudio(uri, item.name)
            } else {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(intent, "Open ${item.name}"))
                }.onFailure {
                    Toast.makeText(context, "No app installed to open this file", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            detailsTarget = item
        }
    }

    val shareEntry: (RecentFileEntry) -> Unit = { item ->
        val intent = if (item.uri != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = item.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, item.uri)
                putExtra(Intent.EXTRA_SUBJECT, item.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, item.name)
                putExtra(Intent.EXTRA_TEXT, item.name)
            }
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share ${item.name}"))
        }.onFailure {
            Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
        }
    }

    val displayedEntries = remember(entries.toList(), searchQuery, sortOrder) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        val filtered = if (q.isEmpty()) entries.toList() else entries.filter {
            it.name.lowercase(Locale.ROOT).contains(q)
        }
        when (sortOrder) {
            RecentSortOrder.NEWEST -> filtered.sortedByDescending { it.lastModifiedMs }
            RecentSortOrder.NAME -> filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
            RecentSortOrder.SIZE -> filtered.sortedByDescending { it.sizeBytes }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("file_manager_recent_screen")
    ) {
        // Exact Top Bar: Back '<' | Centered "Recent" | Search + 3-dot Menu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color.White)
                .padding(horizontal = 4.dp)
        ) {
            if (isSearchMode) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            isSearchMode = false
                            searchQuery = ""
                        },
                        modifier = Modifier.testTag("recent_search_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Close search",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 17.sp,
                            color = Color(0xFF111111)
                        ),
                        cursorBrush = SolidColor(Color(0xFF111111)),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search recent files…",
                                        fontFamily = InterFontFamily,
                                        fontSize = 17.sp,
                                        color = Color(0xFF8E9299)
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recent_search_input")
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color(0xFF555555)
                            )
                        }
                    }
                }
            } else {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("recent_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = "Recent",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = Color(0xFF111111),
                    modifier = Modifier.align(Alignment.Center)
                )

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isSearchMode = true },
                        modifier = Modifier.testTag("recent_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search recent files",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showTopOverflow = true },
                            modifier = Modifier.testTag("recent_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showTopOverflow,
                            onDismissRequest = { showTopOverflow = false },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = Color.White,
                            shadowElevation = 10.dp,
                            tonalElevation = 0.dp
                        ) {
                            RecentSortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (order == sortOrder) "${order.label} ✓" else order.label,
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.5.sp,
                                            color = Color(0xFF111111)
                                        )
                                    },
                                    onClick = {
                                        sortOrder = order
                                        showTopOverflow = false
                                    }
                                )
                            }
                            HorizontalDivider(color = Color(0xFFEEEEEE))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Add file",
                                        fontFamily = InterFontFamily,
                                        fontSize = 15.5.sp,
                                        color = Color(0xFF111111)
                                    )
                                },
                                onClick = {
                                    showTopOverflow = false
                                    addFileLauncher.launch(arrayOf("*/*"))
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Refresh",
                                        fontFamily = InterFontFamily,
                                        fontSize = 15.5.sp,
                                        color = Color(0xFF111111)
                                    )
                                },
                                onClick = {
                                    showTopOverflow = false
                                    onRefreshStorage()
                                    scope.launch { reloadEntries() }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (displayedEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                MediaEmptyFolderState(
                    title = if (searchQuery.isNotBlank()) "No matching files" else "No recent files yet",
                    subtitle = if (searchQuery.isNotBlank()) {
                        "Try another file name."
                    } else {
                        "Connect a device folder or pick files to view and manage your recent files here."
                    },
                    primaryLabel = "Connect Downloads folder",
                    secondaryLabel = "Pick a file",
                    accentColor = Color(0xFF4252E8),
                    onPrimaryClick = {
                        connectFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                    },
                    onSecondaryClick = {
                        addFileLauncher.launch(arrayOf("*/*"))
                    }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.White),
                contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
            ) {
                items(displayedEntries, key = { it.id }) { item ->
                    RecentFileRow(
                        item = item,
                        menuExpanded = activeRowMenuId == item.id,
                        onRowClick = { openEntry(item) },
                        onOpenMenu = { activeRowMenuId = item.id },
                        onDismissMenu = { activeRowMenuId = null },
                        onShare = {
                            activeRowMenuId = null
                            shareEntry(item)
                        },
                        onRename = {
                            activeRowMenuId = null
                            renameTarget = item
                        },
                        onMoveTo = {
                            activeRowMenuId = null
                            moveTarget = item
                        },
                        onDelete = {
                            activeRowMenuId = null
                            deleteTarget = item
                        },
                        onDetails = {
                            activeRowMenuId = null
                            detailsTarget = item
                        }
                    )
                }
            }
        }
    }

    // Rename Dialog
    renameTarget?.let { target ->
        var newNameInput by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Rename",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF111111)
                )
            },
            text = {
                OutlinedTextField(
                    value = newNameInput,
                    onValueChange = { newNameInput = it },
                    singleLine = true,
                    label = { Text("File name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recent_rename_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = newNameInput.trim()
                        if (cleaned.isNotEmpty() && cleaned != target.name) {
                            scope.launch {
                                val updatedUri = if (target.uri != null) {
                                    toolsRepo.renameFile(target.uri, target.isLocalFile, cleaned)
                                } else {
                                    null
                                }
                                val idx = entries.indexOfFirst { it.id == target.id }
                                if (idx >= 0) {
                                    entries[idx] = entries[idx].copy(
                                        name = cleaned,
                                        uri = updatedUri ?: entries[idx].uri
                                    )
                                }
                                Toast.makeText(context, "Renamed to $cleaned", Toast.LENGTH_SHORT).show()
                                if (target.backedByFile != null) onRefreshStorage()
                            }
                        }
                        renameTarget = null
                    },
                    modifier = Modifier.testTag("recent_rename_confirm")
                ) {
                    Text("Rename", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Move to Bottom Sheet
    moveTarget?.let { target ->
        val destinations = listOf("Downloads", "Documents", "Music", "Saved")
        ModalBottomSheet(
            onDismissRequest = { moveTarget = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Move to",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = Color(0xFF111111)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = target.name,
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = Color(0xFF767676),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(14.dp))
                destinations.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) {
                                val backed = target.backedByFile
                                moveTarget = null
                                if (backed != null) {
                                    scope.launch {
                                        val moved = toolsRepo.moveFileToAppFolder(backed, folder)
                                        onRefreshStorage()
                                        reloadEntries()
                                        Toast.makeText(
                                            context,
                                            if (moved != null) "Moved to $folder" else "Could not move file",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = Color(0xFF333333),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = folder,
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            color = Color(0xFF111111)
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFEEEEEE))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) {
                            moveFolderPicker.launch(null)
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = ToolsColors.SizeLinkBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Choose another folder…",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.5.sp,
                        color = ToolsColors.SizeLinkBlue
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Delete file?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF111111)
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.name}\" from Recent files?",
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    color = Color(0xFF444444)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            target.backedByFile?.let { file ->
                                toolsRepo.deleteWhatsAppFiles(listOf(file))
                                onRefreshStorage()
                            }
                            entries.removeAll { it.id == target.id }
                            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                        }
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("recent_delete_confirm")
                ) {
                    Text("Delete", color = ToolsColors.CoralRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Details Dialog
    detailsTarget?.let { target ->
        val dateText = remember(target.lastModifiedMs) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(target.lastModifiedMs))
        }
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Details",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF111111)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailLine("Name", target.name)
                    DetailLine("Type", target.mimeType.ifBlank { "File" })
                    DetailLine(
                        "Size",
                        if (target.sizeBytes > 0L) ToolsStorageRepository.formatBytes(target.sizeBytes) else "Unknown"
                    )
                    DetailLine("Modified", dateText)
                    DetailLine("Location", target.folderPath)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsTarget = null }) {
                    Text("OK", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = Color(0xFF767676)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = InterFontFamily,
            fontSize = 14.5.sp,
            color = Color(0xFF111111)
        )
    }
}

@Composable
private fun RecentFileRow(
    item: RecentFileEntry,
    menuExpanded: Boolean,
    onRowClick: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMoveTo: () -> Unit,
    onDelete: () -> Unit,
    onDetails: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onRowClick)
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)
            .testTag("recent_file_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RecentFileTypeIcon(name = item.name, mimeType = item.mimeType, size = 46.dp)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                lineHeight = 22.sp,
                color = Color(0xFF181A1C),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = formatRelativeTimeAgo(item.lastModifiedMs),
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                color = Color(0xFF93979E),
                maxLines = 1
            )
        }
        Box {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("recent_row_menu_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "File options",
                    tint = Color(0xFF222222),
                    modifier = Modifier.size(22.dp)
                )
            }
            // Exact 5-option floating rounded white popup menu matching screenshot 2
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = onDismissMenu,
                shape = RoundedCornerShape(18.dp),
                containerColor = Color.White,
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .width(178.dp)
                    .testTag("recent_row_popup_menu")
            ) {
                RecentPopupMenuItem(label = "Share", onClick = onShare, testTag = "recent_action_share")
                RecentPopupMenuItem(label = "Rename", onClick = onRename, testTag = "recent_action_rename")
                RecentPopupMenuItem(label = "Move to", onClick = onMoveTo, testTag = "recent_action_move_to")
                RecentPopupMenuItem(label = "Delete", onClick = onDelete, testTag = "recent_action_delete")
                RecentPopupMenuItem(label = "Details", onClick = onDetails, testTag = "recent_action_details")
            }
        }
    }
}

@Composable
private fun RecentPopupMenuItem(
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
                color = Color(0xFF1A1C1E)
            )
        },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun RecentFileTypeIcon(
    name: String,
    mimeType: String,
    size: Dp = 46.dp
) {
    val lower = name.lowercase(Locale.ROOT)
    when {
        lower.endsWith(".pdf") || mimeType == "application/pdf" -> {
            RecentPdfSquircleIcon(size = size)
        }
        mimeType.startsWith("audio/") || lower.endsWith(".m4a") || lower.endsWith(".mp3") || lower.endsWith(".opus") || lower.endsWith(".wav") -> {
            ToolsMusicIcon(size = size)
        }
        mimeType.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".mkv") -> {
            ToolsVideosIcon(size = size)
        }
        mimeType.startsWith("image/") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") -> {
            ToolsImagesIcon(size = size)
        }
        lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".7z") -> {
            ToolsZipsIcon(size = size)
        }
        lower.endsWith(".apk") -> {
            ToolsAppsAndroidIcon(size = size)
        }
        lower.endsWith(".doc") || lower.endsWith(".docx") || lower.endsWith(".txt") || lower.endsWith(".xls") || lower.endsWith(".xlsx") -> {
            ToolsDocumentsIcon(size = size)
        }
        else -> {
            ToolsOthersDocIcon(size = size)
        }
    }
}

/**
 * Exact coral-red PDF squircle icon matching reference screenshots:
 * rounded coral-red square (#F35140) with bold white "PDF" text and two white lines below.
 */
@Composable
private fun RecentPdfSquircleIcon(size: Dp = 46.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF35140))
    ) {
        Text(
            text = "PDF",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            letterSpacing = 0.2.sp,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 7.dp)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val barHeight = h * 0.095f
            val corner = CornerRadius(barHeight / 2f, barHeight / 2f)
            // First full-width white line
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.17f, h * 0.56f),
                size = Size(w * 0.64f, barHeight),
                cornerRadius = corner
            )
            // Second shorter white line
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.17f, h * 0.74f),
                size = Size(w * 0.34f, barHeight),
                cornerRadius = corner
            )
        }
    }
}

private fun formatRelativeTimeAgo(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Recently"
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> if (mins == 1L) "1 min ago" else "$mins mins ago"
        hours < 24L -> if (hours == 1L) "1 hour ago" else "$hours hours ago"
        days == 1L -> "Yesterday"
        days < 7L -> "$days days ago"
        else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(timestampMs))
    }
}
