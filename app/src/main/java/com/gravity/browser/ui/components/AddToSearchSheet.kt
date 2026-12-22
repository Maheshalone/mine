package com.gravity.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gravity.browser.R
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.OpenTab
import com.gravity.browser.omnibox.fusebox.FuseboxCarouselItem
import com.gravity.browser.omnibox.fusebox.FuseboxCarouselSlot
import com.gravity.browser.omnibox.fusebox.FuseboxContextPopup
import com.gravity.browser.omnibox.fusebox.FuseboxContextPopupRules
import com.gravity.browser.omnibox.fusebox.FuseboxHorizontalAttachmentsContainer
import com.gravity.browser.omnibox.fusebox.FuseboxListItem
import com.gravity.browser.omnibox.fusebox.FuseboxVerticalAttachments
import com.gravity.browser.omnibox.fusebox.FuseboxVerticalAttachmentsRules
import com.gravity.browser.ui.theme.InterFontFamily

private val SheetInk = Color(0xFF1F1F1F)
private val SheetSubtitle = Color(0xFF444746)
private val SheetCardBg = Color(0xFFF0F2F4)
private val SheetDivider = Color(0xFFE6EAED)
private val SheetHandle = Color(0xFFC4C7C5)
private val SheetScrim = Color(0x5C000000)

/**
 * "Add to your search" bottom sheet backed by Chromium's `FuseboxContextPopup` layout
 * (`res/layout/fusebox_context_popup.xml`) with working Gallery, Camera, Tabs picker,
 * inline Recent tabs, Files picker, Ask about this page, AI Mode, Create images, and Canvas.
 */
@Composable
fun AddToSearchSheetOverlay(
    visible: Boolean,
    showAskAboutPage: Boolean = true,
    openTabs: List<OpenTab>,
    onDismiss: () -> Unit,
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit,
    onAttachTab: (OpenTab) -> Unit,
    onAskAboutPageClick: () -> Unit,
    onAiModeClick: () -> Unit,
    onFilesClick: () -> Unit,
    onCreateImagesClick: () -> Unit,
    onCanvasClick: () -> Unit
) {
    var isExpanded by remember(visible) { mutableStateOf(false) }
    var showTabPicker by remember(visible) { mutableStateOf(false) }
    val recentWebTabs = remember(openTabs) {
        openTabs.filter { !it.isNewTab }.take(FuseboxContextPopupRules.MAX_INLINE_RECENT_TABS)
    }

    if (visible) {
        BackHandler {
            if (showTabPicker) showTabPicker = false else onDismiss()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(170)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SheetScrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(220)) + fadeIn(tween(150)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(180)) + fadeOut(tween(130)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .padding(top = 72.dp)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("add_to_search_sheet")
            ) {
                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 4.dp, bottom = 10.dp)
                ) {
                    val isCompactHeight = maxHeight < 420.dp
                    if (showTabPicker) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(SheetHandle)
                                )
                            }
                            TabAttachmentPickerContent(
                                tabs = openTabs,
                                onBack = { showTabPicker = false },
                                onSelectTab = { tab ->
                                    showTabPicker = false
                                    onAttachTab(tab)
                                }
                            )
                        }
                    } else {
                        val visibility = FuseboxContextPopupRules.computeSectionVisibility(
                            showDragHandle = true,
                            hasCurrentTabOption = showAskAboutPage,
                            pinCurrentTabToTop = false,
                            showAttachmentsHeader = true,
                            recentTabCount = recentWebTabs.size,
                            hasAttachmentsSection = true,
                            hasPinnedTools = true,
                            hasAccordionFileOption = true,
                            hasAccordionDriveOption = false,
                            hasAccordionTools = true,
                            hasAccordionModels = false,
                            isAccordionExpanded = isExpanded
                        )

                        FuseboxContextPopup(
                            inkColor = SheetInk,
                            subtitleColor = SheetSubtitle,
                            dividerColor = SheetDivider,
                            handleColor = SheetHandle,
                            visibility = visibility,
                            isAccordionExpanded = isExpanded,
                            onToggleAccordion = { isExpanded = !isExpanded },
                            attachmentsStubContent = {
                                val galleryLabel = stringResource(R.string.fusebox_pick_picture)
                                val cameraLabel = stringResource(R.string.fusebox_camera)
                                val tabsLabel = stringResource(R.string.fusebox_pick_tabs)
                                val carouselItems = listOf(
                                    FuseboxCarouselItem(
                                        slot = FuseboxCarouselSlot.PICK_PICTURE,
                                        label = galleryLabel,
                                        testTag = "add_gallery_button",
                                        onClick = onGalleryClick,
                                        icon = { GalleryAddIcon(tint = SheetInk, size = 24.dp) }
                                    ),
                                    FuseboxCarouselItem(
                                        slot = FuseboxCarouselSlot.CAMERA,
                                        label = cameraLabel,
                                        testTag = "add_camera_button",
                                        onClick = onCameraClick,
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoCamera,
                                                contentDescription = null,
                                                tint = SheetInk,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    ),
                                    FuseboxCarouselItem(
                                        slot = FuseboxCarouselSlot.PICK_TABS,
                                        label = tabsLabel,
                                        testTag = "add_tabs_button",
                                        onClick = { showTabPicker = true },
                                        icon = { TabsGridIcon(tint = SheetInk, size = 23.dp) }
                                    )
                                )
                                val useVertical = FuseboxVerticalAttachmentsRules.shouldUseVerticalLayout(
                                    isCompactHeight = isCompactHeight,
                                    preferVerticalList = false
                                )
                                if (useVertical) {
                                    FuseboxVerticalAttachments(
                                        items = carouselItems,
                                        textColor = SheetInk,
                                        subtextColor = SheetSubtitle
                                    )
                                } else {
                                    FuseboxHorizontalAttachmentsContainer(
                                        items = carouselItems,
                                        tileBackgroundColor = SheetCardBg,
                                        textColor = SheetInk
                                    )
                                }
                            },
                            recentTabsContent = {
                                recentWebTabs.forEach { tab ->
                                    RecentTabRow(tab = tab, onClick = { onAttachTab(tab) })
                                }
                            },
                            addCurrentTabRow = {
                                FuseboxListItem(
                                    text = "Ask about this page",
                                    textColor = SheetInk,
                                    subtextColor = SheetSubtitle,
                                    testTag = "add_ask_about_page",
                                    onClick = onAskAboutPageClick,
                                    startIcon = { GoogleGIcon(size = 24.dp) }
                                )
                            },
                            pinnedToolsContent = {
                                FuseboxListItem(
                                    text = "AI Mode",
                                    subtext = "Brainstorm and summarise",
                                    textColor = SheetInk,
                                    subtextColor = SheetSubtitle,
                                    testTag = "add_ai_mode",
                                    onClick = onAiModeClick,
                                    startIcon = { SparkleSearchIcon(tint = SheetInk, size = 24.dp) }
                                )
                            },
                            accordionPickFileRow = {
                                FuseboxListItem(
                                    text = "Files",
                                    textColor = SheetInk,
                                    subtextColor = SheetSubtitle,
                                    testTag = "add_files_button",
                                    onClick = onFilesClick,
                                    startIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = SheetInk,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                )
                            },
                            accordionToolsContent = {
                                FuseboxListItem(
                                    text = "Create images",
                                    subtext = "Visualise and edit",
                                    textColor = SheetInk,
                                    subtextColor = SheetSubtitle,
                                    testTag = "add_create_images_button",
                                    onClick = onCreateImagesClick,
                                    startIcon = { CreateImageIcon(tint = SheetInk, size = 24.dp) }
                                )
                                FuseboxListItem(
                                    text = "Canvas",
                                    subtext = "Build and code",
                                    textColor = SheetInk,
                                    subtextColor = SheetSubtitle,
                                    testTag = "add_canvas_button",
                                    onClick = onCanvasClick,
                                    startIcon = { CanvasDocIcon(tint = SheetInk, size = 24.dp) }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTabRow(
    tab: OpenTab,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(SheetCardBg),
            contentAlignment = Alignment.Center
        ) {
            if (tab.domain.isNotBlank()) {
                AsyncImage(
                    model = BrowserStaticContent.faviconUrl(tab.domain, 48),
                    contentDescription = tab.domain,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = SheetSubtitle,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tab.title.ifBlank { tab.domain },
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (tab.domain.isNotBlank()) {
                Text(
                    text = tab.domain,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = SheetSubtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TabAttachmentPickerContent(
    tabs: List<OpenTab>,
    onBack: () -> Unit,
    onSelectTab: (OpenTab) -> Unit
) {
    val webTabs = remember(tabs) { tabs.filter { !it.isNewTab } }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = "Back to add options" }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = SheetInk
                )
            }
            Text(
                text = "Attach an open tab",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = SheetInk
            )
        }
        HorizontalDivider(thickness = 0.8.dp, color = SheetDivider)
        if (webTabs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp, horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No open web pages yet to attach.",
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    color = SheetSubtitle
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                webTabs.forEach { tab ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SheetCardBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (tab.domain.isNotBlank()) {
                                AsyncImage(
                                    model = BrowserStaticContent.faviconUrl(tab.domain, 64),
                                    contentDescription = tab.domain,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = SheetSubtitle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tab.title.ifBlank { tab.domain },
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                color = SheetInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tab.domain.ifBlank { tab.url },
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = SheetSubtitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
