package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.OpenTab
import com.gravity.browser.model.TabGroup
import com.gravity.browser.ui.components.BrowserPlusIcon
import com.gravity.browser.ui.components.GoogleGIcon
import com.gravity.browser.ui.components.GoogleLensIcon
import com.gravity.browser.ui.components.HistoryClockIcon
import com.gravity.browser.ui.components.InactiveTabsDashedIcon
import com.gravity.browser.ui.components.NewTabRingIcon
import com.gravity.browser.ui.components.SelectTabsCheckboxIcon
import com.gravity.browser.ui.components.TabCounterIcon
import com.gravity.browser.ui.components.TabGroupDiamondIcon
import com.gravity.browser.ui.components.TabGroupsGridIcon
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily

/* ==================== Exact Screenshot 1 & 2 Palette Tokens ==================== */

private val TabsBgWhite = Color(0xFFFFFFFF)
private val TabsTealPrimary = Color(0xFF005F6D)
private val TabsSegmentTrackBg = Color(0xFFF1F3F5)
private val TabsSearchPillBg = Color(0xFFE8EBEE)
private val TabsInactiveBannerBg = Color(0xFFEEF1F3)
private val TabsInactiveCardFrame = Color(0xFFE6E8EB)
private val TabsIncognitoCardFrame = Color(0xFF202124)
private val TabsInkPrimary = Color(0xFF1A1C1E)
private val TabsInkSecondary = Color(0xFF3C4043)
private val TabsIconInk = Color(0xFF232528)
private val TabsMenuBorder = Color(0xFFE8EAEE)

/**
 * Pixel-exact Tabs switcher screen matching Screenshot 1 (`image_d9c0f8e6.png`)
 * and its 3-dot overflow popup matching Screenshot 2 (`image_de023073.png`).
 * Displays live WebView preview bitmaps for every visited tab.
 */
@Composable
fun TabsScreen(
    tabs: List<OpenTab>,
    tabGroups: List<TabGroup>,
    inactiveTabs: List<OpenTab>,
    activeTabId: String,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseTabs: (Set<String>) -> Unit,
    onCloseAllTabs: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onCreateGroupForTabs: (Set<String>, String) -> Unit,
    onOpenHistory: () -> Unit,
    onDeleteBrowsingData: () -> Unit,
    onOpenSettings: () -> Unit,
    hasOtherWindow: Boolean = false,
    onMoveTabsToOtherWindow: (Set<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 0 = Tabs grid, 1 = Tab groups
    var selectedSegment by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showInactiveOnly by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val activeIsIncognito = tabs.find { it.id == activeTabId }?.isIncognito == true
    val hasIncognitoTabs = tabs.any { it.isIncognito }
    val hasRegularTabs = tabs.any { !it.isIncognito }
    var showIncognitoPane by remember(hasIncognitoTabs, hasRegularTabs, activeIsIncognito) {
        mutableStateOf(
            when {
                hasIncognitoTabs && !hasRegularTabs -> true
                !hasIncognitoTabs -> false
                else -> activeIsIncognito
            }
        )
    }

    BackHandler {
        when {
            showOverflowMenu -> showOverflowMenu = false
            isSelectionMode -> {
                isSelectionMode = false
                selectedIds = emptySet()
            }
            showInactiveOnly -> showInactiveOnly = false
            selectedSegment == 1 -> selectedSegment = 0
            else -> onBack()
        }
    }

    val filteredTabs = remember(tabs, inactiveTabs, searchQuery, showInactiveOnly, hasIncognitoTabs, hasRegularTabs, showIncognitoPane) {
        val modelFiltered = if (hasIncognitoTabs && hasRegularTabs) {
            tabs.filter { it.isIncognito == showIncognitoPane }
        } else {
            tabs
        }
        val base = if (showInactiveOnly) inactiveTabs else modelFiltered
        val q = searchQuery.trim()
        if (q.isEmpty()) base else base.filter {
            it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TabsBgWhite)
            .navigationBarsPadding()
            .testTag("tabs_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar (matches Screenshot 1 exactly)
            TabsTopBar(
                tabCount = tabs.size,
                selectedSegment = selectedSegment,
                isSelectionMode = isSelectionMode,
                selectedCount = selectedIds.size,
                onNewTab = onNewTab,
                onSelectSegment = { index ->
                    if (index == 2) {
                        onOpenHistory()
                    } else {
                        selectedSegment = index
                        showInactiveOnly = false
                    }
                },
                onMoreClick = { showOverflowMenu = true },
                onCancelSelection = {
                    isSelectionMode = false
                    selectedIds = emptySet()
                }
            )

            if (selectedSegment == 0) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tabs_grid"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Search your tabs pill
                    item(key = "search_tabs", span = { GridItemSpan(2) }) {
                        TabsSearchPill(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it }
                        )
                    }

                    // Regular vs Incognito pane switcher (shown when both tab models are open)
                    if (hasIncognitoTabs && hasRegularTabs) {
                        item(key = "tab_model_switcher", span = { GridItemSpan(2) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val regularCount = tabs.count { !it.isIncognito }
                                val incognitoCount = tabs.count { it.isIncognito }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (!showIncognitoPane) TabsTealPrimary else TabsSegmentTrackBg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { showIncognitoPane = false }
                                        .testTag("tabs_regular_pane_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Tabs ($regularCount)",
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.5.sp,
                                            color = if (!showIncognitoPane) TabsBgWhite else TabsInkPrimary
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (showIncognitoPane) TabsIncognitoCardFrame else TabsSegmentTrackBg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { showIncognitoPane = true }
                                        .testTag("tabs_incognito_pane_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Incognito ($incognitoCount)",
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.5.sp,
                                            color = if (showIncognitoPane) TabsBgWhite else TabsInkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // (N) inactive item banner card
                    item(key = "inactive_banner", span = { GridItemSpan(2) }) {
                        InactiveItemsBanner(
                            count = inactiveTabs.size,
                            showingInactiveOnly = showInactiveOnly,
                            onClick = {
                                if (inactiveTabs.isNotEmpty()) {
                                    showInactiveOnly = !showInactiveOnly
                                }
                            }
                        )
                    }

                    if (showInactiveOnly) {
                        item(key = "inactive_filter_bar", span = { GridItemSpan(2) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Showing inactive tabs",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TabsTealPrimary
                                )
                                TextButton(onClick = {
                                    onCloseTabs(inactiveTabs.map { it.id }.toSet())
                                    showInactiveOnly = false
                                }) {
                                    Text(
                                        text = "Close all",
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TabsTealPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Real Tab Preview Cards
                    items(
                        items = filteredTabs,
                        key = { it.id }
                    ) { tab ->
                        val isActive = tab.id == activeTabId
                        val isSelected = tab.id in selectedIds
                        TabPreviewCard(
                            tab = tab,
                            isActive = isActive,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedIds = if (isSelected) {
                                        selectedIds - tab.id
                                    } else {
                                        selectedIds + tab.id
                                    }
                                } else {
                                    onSelectTab(tab.id)
                                }
                            },
                            onClose = { onCloseTab(tab.id) }
                        )
                    }

                    if (filteredTabs.isEmpty()) {
                        item(key = "empty_tabs_search", span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (showInactiveOnly) "No inactive tabs" else "No matching tabs",
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    color = TabsInkSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                // Tab Groups Segment View
                TabGroupsListView(
                    tabGroups = tabGroups,
                    tabs = tabs,
                    onCreateGroup = {
                        onCreateGroupForTabs(setOf(activeTabId), "Group ${tabGroups.size + 1}")
                    },
                    onOpenTab = onSelectTab,
                    modifier = Modifier.weight(1f)
                )
            }

            // Contextual bottom bar when "Select tabs" multi-select mode is active
            if (isSelectionMode) {
                Surface(
                    color = TabsBgWhite,
                    shadowElevation = 8.dp,
                    border = BorderStroke(0.6.dp, TabsMenuBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onCreateGroupForTabs(
                                        selectedIds,
                                        "Group ${tabGroups.size + 1}"
                                    )
                                    isSelectionMode = false
                                    selectedIds = emptySet()
                                    selectedSegment = 1
                                }
                            },
                            enabled = selectedIds.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Group (${selectedIds.size})",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = if (selectedIds.isNotEmpty()) TabsTealPrimary else TabsInkSecondary
                            )
                        }
                        TextButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onMoveTabsToOtherWindow(selectedIds)
                                    isSelectionMode = false
                                    selectedIds = emptySet()
                                }
                            },
                            enabled = selectedIds.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tabs_move_selected_window_button")
                        ) {
                            Text(
                                text = "Move (${selectedIds.size})",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = if (selectedIds.isNotEmpty()) TabsTealPrimary else TabsInkSecondary
                            )
                        }
                        Button(
                            onClick = {
                                onCloseTabs(selectedIds)
                                isSelectionMode = false
                                selectedIds = emptySet()
                            },
                            enabled = selectedIds.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = TabsTealPrimary),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Close (${selectedIds.size})",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Exact Screenshot 2 Popup Overflow Menu
        TabsOverflowMenuOverlay(
            visible = showOverflowMenu,
            onDismiss = { showOverflowMenu = false },
            hasOtherWindow = hasOtherWindow,
            onNewTab = onNewTab,
            onNewIncognitoTab = onNewIncognitoTab,
            onNewTabGroup = {
                onCreateGroupForTabs(setOf(activeTabId), "Group ${tabGroups.size + 1}")
                selectedSegment = 1
            },
            onMoveToOtherWindow = {
                val targetId = activeTabId.takeIf { it.isNotBlank() } ?: filteredTabs.firstOrNull()?.id
                if (targetId != null) {
                    onMoveTabsToOtherWindow(setOf(targetId))
                }
            },
            onCloseAllTabs = onCloseAllTabs,
            onSelectTabs = {
                isSelectionMode = true
                selectedIds = setOf(activeTabId)
            },
            onDeleteBrowsingData = onDeleteBrowsingData,
            onSettings = onOpenSettings
        )
    }
}

@Composable
private fun TabsTopBar(
    tabCount: Int,
    selectedSegment: Int,
    isSelectionMode: Boolean,
    selectedCount: Int,
    onNewTab: () -> Unit,
    onSelectSegment: (Int) -> Unit,
    onMoreClick: () -> Unit,
    onCancelSelection: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (isSelectionMode) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancelSelection) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel selection",
                        tint = TabsInkPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedCount == 0) "Select tabs" else "$selectedCount selected",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 19.sp,
                    color = TabsInkPrimary
                )
            }
        } else {
            // Left teal rounded-square '+' New Tab button (matches Screenshot 1)
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .clickable(role = Role.Button, onClick = onNewTab)
                    .testTag("tabs_new_tab_button")
                    .semantics { contentDescription = "New tab" },
                shape = RoundedCornerShape(15.dp),
                color = TabsTealPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BrowserPlusIcon(tint = TabsBgWhite, size = 24.dp)
                }
            }

            // Center 3-segment switcher pill ([N] | Tab Groups | History)
            Surface(
                shape = RoundedCornerShape(25.dp),
                color = TabsSegmentTrackBg,
                modifier = Modifier.height(50.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SegmentPillItem(
                        selected = selectedSegment == 0,
                        contentDesc = "Open tabs",
                        onClick = { onSelectSegment(0) },
                        modifier = Modifier.testTag("tabs_segment_tabs")
                    ) {
                        TabCounterIcon(
                            tabCount = tabCount,
                            tint = TabsInkPrimary
                        )
                    }

                    SegmentPillItem(
                        selected = selectedSegment == 1,
                        contentDesc = "Tab groups",
                        onClick = { onSelectSegment(1) },
                        modifier = Modifier.testTag("tabs_segment_groups")
                    ) {
                        TabGroupsGridIcon(tint = TabsInkPrimary, size = 21.dp)
                    }

                    SegmentPillItem(
                        selected = false,
                        contentDesc = "History",
                        onClick = { onSelectSegment(2) },
                        modifier = Modifier.testTag("tabs_segment_history")
                    ) {
                        HistoryClockIcon(tint = TabsInkPrimary, size = 21.dp)
                    }
                }
            }

            // Right 3-dot overflow button
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier
                    .testTag("tabs_more_button")
                    .semantics { contentDescription = "More tab options" }
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = null,
                    tint = TabsInkPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

@Composable
private fun SegmentPillItem(
    selected: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .width(50.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = contentDesc },
        shape = RoundedCornerShape(21.dp),
        color = if (selected) TabsBgWhite else Color.Transparent,
        shadowElevation = if (selected) 1.5.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun TabsSearchPill(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(25.dp),
        color = TabsSearchPillBg,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("tabs_search_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search your tabs",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.5.sp,
                        color = TabsInkSecondary
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 16.5.sp,
                        color = TabsInkPrimary
                    ),
                    cursorBrush = SolidColor(TabsTealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tabs_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = TabsInkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InactiveItemsBanner(
    count: Int,
    showingInactiveOnly: Boolean,
    onClick: () -> Unit
) {
    val label = if (count == 1) "(1) inactive item" else "($count) inactive items"
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("tabs_inactive_banner"),
        shape = RoundedCornerShape(24.dp),
        color = TabsInactiveBannerBg,
        border = if (showingInactiveOnly) BorderStroke(1.5.dp, TabsTealPrimary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InactiveTabsDashedIcon(tint = TabsTealPrimary, size = 25.dp)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.5.sp,
                    lineHeight = 22.sp,
                    color = TabsInkPrimary
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "Unused or duplicate tabs and groups",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    color = TabsInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "View inactive items",
                tint = TabsInkPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TabPreviewCard(
    tab: OpenTab,
    isActive: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit
) {
    val frameColor = when {
        isActive && !tab.isIncognito -> TabsTealPrimary
        tab.isIncognito -> TabsIncognitoCardFrame
        else -> TabsInactiveCardFrame
    }
    val contentTint = if (isActive || tab.isIncognito) TabsBgWhite else TabsInkPrimary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (isSelected) {
                    Modifier.border(2.5.dp, TabsTealPrimary, RoundedCornerShape(20.dp))
                } else Modifier
            )
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("tab_card_${tab.id}"),
        shape = RoundedCornerShape(20.dp),
        color = frameColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 5.dp, end = 5.dp, bottom = 5.dp)
        ) {
            // Card Header: Favicon + Fading Title + Close/Check
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(start = 9.dp, end = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabCardFavicon(tab = tab, isActive = isActive)

                Spacer(modifier = Modifier.width(8.dp))

                // Title with smooth fade-out edge into the frame background (matches Screenshot 1)
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tab.title.ifBlank { if (tab.isNewTab) "New tab" else tab.domain },
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = contentTint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(22.dp)
                            .height(22.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, frameColor)
                                )
                            )
                    )
                }

                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) TabsBgWhite else Color.Transparent)
                            .border(
                                width = 1.6.dp,
                                color = contentTint,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = TabsTealPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClose)
                            .semantics { contentDescription = "Close ${tab.title}" }
                            .testTag("tab_close_${tab.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Inner Preview Container showing REAL WebView Bitmap or miniature Start Page
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp)),
                shape = RoundedCornerShape(15.dp),
                color = if (tab.isIncognito && tab.isNewTab) Color(0xFF282A2D) else TabsBgWhite
            ) {
                val preview = tab.previewBitmap
                when {
                    preview != null && !preview.isRecycled -> {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = "${tab.title} preview",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    tab.isNewTab -> {
                        MiniStartPagePreview(isIncognito = tab.isIncognito)
                    }
                    else -> {
                        MiniLoadingWireframePreview(domain = tab.domain)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabCardFavicon(
    tab: OpenTab,
    isActive: Boolean
) {
    val domain = tab.domain.lowercase()
    when {
        tab.isNewTab && isActive && !tab.isIncognito -> {
            NewTabRingIcon(tint = TabsBgWhite, size = 19.dp)
        }
        tab.isNewTab -> {
            GoogleGIcon(size = 18.dp)
        }
        domain.contains("google.com") -> {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(TabsBgWhite),
                contentAlignment = Alignment.Center
            ) {
                GoogleGIcon(size = 16.dp)
            }
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(21.dp)
                    .clip(CircleShape)
                    .background(TabsBgWhite),
                contentAlignment = Alignment.Center
            ) {
                SubcomposeAsyncImage(
                    model = BrowserStaticContent.faviconUrl(domain, 64),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape),
                    error = {
                        Text(
                            text = domain.firstOrNull()?.uppercase() ?: "W",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = TabsTealPrimary
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun MiniStartPagePreview(isIncognito: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isIncognito) IncognitoPageBg else TabsBgWhite)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = if (isIncognito) Alignment.Start else Alignment.CenterHorizontally
    ) {
        if (isIncognito) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE8EAED)),
                contentAlignment = Alignment.Center
            ) {
                IncognitoHatGlassesIcon(tint = IncognitoPageBg, size = 18.dp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "You\u2019ve gone Incognito",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFECEEF0)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF35373A))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF35373A))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF35373A))
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF1E2023))
            )
        } else {
            // Miniature Search pill matching Screenshot 1's active "New tab" card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF1F3F5),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoogleGIcon(size = 13.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Search Google or typ...",
                        fontFamily = InterFontFamily,
                        fontSize = 7.5.sp,
                        color = TabsInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = TabsInkPrimary,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    GoogleLensIcon(tint = TabsInkPrimary, size = 10.dp)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            // Subtle miniature shortcut row circles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF0F4F9))
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF4F6F9))
            )
        }
    }
}

@Composable
private fun MiniLoadingWireframePreview(domain: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TabsBgWhite)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = domain.ifBlank { "Loading..." },
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = TabsInkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFE9EEF6))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF0F4F9))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFE9EEF6))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFE9EEF6))
        )
    }
}

@Composable
private fun TabGroupsListView(
    tabGroups: List<TabGroup>,
    tabs: List<OpenTab>,
    onCreateGroup: () -> Unit,
    onOpenTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabGroups.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TabGroupsGridIcon(tint = TabsTealPrimary, size = 44.dp)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No tab groups yet",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    color = TabsInkPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Organize related tabs together to keep your workspace clean.",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = TabsInkSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onCreateGroup,
                    colors = ButtonDefaults.buttonColors(containerColor = TabsTealPrimary),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Text(text = "New tab group", fontFamily = InterFontFamily)
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tabGroups, key = { it.id }) { group ->
                val groupTabs = tabs.filter { it.groupId == group.id }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TabsInactiveBannerBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            groupTabs.firstOrNull()?.let { onOpenTab(it.id) }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(group.colorHex))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.title,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                color = TabsInkPrimary
                            )
                            Text(
                                text = "${groupTabs.size} tab${if (groupTabs.size == 1) "" else "s"}",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = TabsInkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TabsInkPrimary
                        )
                    }
                }
            }
        }
    }
}

/* ==================== Screenshot 2: Exact Tabs 3-Dot Overflow Menu ==================== */

@Composable
fun TabsOverflowMenuOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    hasOtherWindow: Boolean = false,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onNewTabGroup: () -> Unit,
    onMoveToOtherWindow: () -> Unit = {},
    onCloseAllTabs: () -> Unit,
    onSelectTabs: () -> Unit,
    onDeleteBrowsingData: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("tabs_overflow_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(140)) + scaleIn(
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0.92f, 0.04f),
                animationSpec = tween(170)
            ),
            exit = fadeOut(animationSpec = tween(110)) + scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.92f, 0.04f),
                animationSpec = tween(110)
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 6.dp, end = 8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .widthIn(min = 236.dp, max = 264.dp)
                    .testTag("tabs_overflow_menu_card"),
                shape = RoundedCornerShape(26.dp),
                color = TabsBgWhite,
                shadowElevation = 10.dp,
                border = BorderStroke(0.6.dp, TabsMenuBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    TabsMenuRow(
                        label = "New tab",
                        onClick = { onDismiss(); onNewTab() },
                        icon = { TabsRoundedSquarePlusIcon(tint = TabsIconInk) }
                    )
                    TabsMenuRow(
                        label = "New Incognito tab",
                        onClick = { onDismiss(); onNewIncognitoTab() },
                        icon = { TabsIncognitoGlyph(tint = TabsIconInk, size = 22.dp) }
                    )
                    TabsMenuRow(
                        label = "New tab group",
                        onClick = { onDismiss(); onNewTabGroup() },
                        icon = { TabGroupDiamondIcon(tint = TabsIconInk, size = 21.dp) }
                    )
                    TabsMenuRow(
                        label = if (hasOtherWindow) "Move to other window" else "Move to new window",
                        onClick = { onDismiss(); onMoveToOtherWindow() },
                        icon = { TabsRoundedSquarePlusIcon(tint = TabsIconInk) }
                    )
                    TabsMenuRow(
                        label = "Close all tabs",
                        onClick = { onDismiss(); onCloseAllTabs() },
                        icon = { TabsCloseXGlyph(tint = TabsIconInk) }
                    )
                    TabsMenuRow(
                        label = "Select tabs",
                        onClick = { onDismiss(); onSelectTabs() },
                        icon = { SelectTabsCheckboxIcon(tint = TabsIconInk, size = 21.dp) }
                    )
                    TabsMenuRow(
                        label = "Delete browsing data",
                        onClick = { onDismiss(); onDeleteBrowsingData() },
                        icon = { TabsTrashGlyph(tint = TabsIconInk) }
                    )
                    TabsMenuRow(
                        label = "Settings",
                        onClick = { onDismiss(); onSettings() },
                        icon = { TabsFilledGearGlyph(tint = TabsIconInk) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabsMenuRow(
    label: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            letterSpacing = (-0.1).sp,
            color = TabsInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ==================== Exact Canvas Icons for Tabs Menu ==================== */

@Composable
private fun TabsRoundedSquarePlusIcon(tint: Color, size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val pad = w * 0.11f
        drawRoundRect(
            color = tint,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = sw)
        )
        drawLine(tint, Offset(w * 0.5f, h * 0.31f), Offset(w * 0.5f, h * 0.69f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.31f, h * 0.5f), Offset(w * 0.69f, h * 0.5f), sw, StrokeCap.Round)
    }
}

@Composable
private fun TabsIncognitoGlyph(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.078f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val hat = Path().apply {
            moveTo(w * 0.24f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.17f)
            lineTo(w * 0.50f, h * 0.22f)
            lineTo(w * 0.64f, h * 0.17f)
            lineTo(w * 0.76f, h * 0.50f)
            close()
        }
        drawPath(hat, color = tint, style = stroke)
        drawLine(tint, Offset(w * 0.10f, h * 0.50f), Offset(w * 0.90f, h * 0.50f), sw, StrokeCap.Round)
        drawCircle(tint, w * 0.125f, Offset(w * 0.32f, h * 0.72f), style = stroke)
        drawCircle(tint, w * 0.125f, Offset(w * 0.68f, h * 0.72f), style = stroke)
        drawArc(tint, 200f, 140f, false, Offset(w * 0.43f, h * 0.66f), Size(w * 0.14f, h * 0.10f), style = stroke)
    }
}

@Composable
private fun TabsCloseXGlyph(tint: Color, size: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val pad = w * 0.18f
        drawLine(tint, Offset(pad, pad), Offset(w - pad, h - pad), sw, StrokeCap.Round)
        drawLine(tint, Offset(w - pad, pad), Offset(pad, h - pad), sw, StrokeCap.Round)
    }
}

@Composable
private fun TabsTrashGlyph(tint: Color, size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(w * 0.39f, h * 0.16f), Offset(w * 0.61f, h * 0.16f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.17f, h * 0.26f), Offset(w * 0.83f, h * 0.26f), sw, StrokeCap.Round)
        drawRoundRect(tint, Offset(w * 0.24f, h * 0.26f), Size(w * 0.52f, h * 0.60f), CornerRadius(w * 0.08f), stroke)
        drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.42f, h * 0.72f), sw * 0.88f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.58f, h * 0.72f), sw * 0.88f, StrokeCap.Round)
    }
}

@Composable
private fun TabsFilledGearGlyph(tint: Color, size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        for (i in 0 until 8) {
            rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.085f, cy - w * 0.41f),
                    size = Size(w * 0.17f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }
        }
        drawCircle(tint, w * 0.31f, Offset(cx, cy))
        drawCircle(TabsBgWhite, w * 0.145f, Offset(cx, cy))
    }
}
