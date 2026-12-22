package com.gravity.browser.omnibox.fusebox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.R
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Resolved visibility state for every section and divider in Chromium's
 * `res/layout/fusebox_context_popup.xml`.
 */
data class FuseboxPopupSectionVisibility(
    val showDragHandle: Boolean,
    val showAddCurrentTabTop: Boolean,
    val showCurrentTabTopDivider: Boolean,
    val showAttachmentsHeader: Boolean,
    val showRecentTabsHeader: Boolean,
    val showRecentTabsContainer: Boolean,
    val showRecentTabsDivider: Boolean,
    val showPinnedSectionTopDivider: Boolean,
    val showAddCurrentTabPinned: Boolean,
    val showPinnedToolsContainer: Boolean,
    val showPinnedSectionBottomDivider: Boolean,
    val showMoreOptionsButton: Boolean,
    val showAccordionContainer: Boolean,
    val showPickFileAccordion: Boolean,
    val showPickDriveAccordion: Boolean,
    val showToolsDivider: Boolean,
    val showToolsHeader: Boolean,
    val showModelsDivider: Boolean,
    val showModelsHeader: Boolean
)

/**
 * Pure Kotlin section-visibility rules mirroring Chromium's `fusebox_context_popup.xml`
 * and its coordinator behavior.
 */
object FuseboxContextPopupRules {
    /** Maximum number of recent web tabs displayed inline inside `fusebox_recent_tabs_container`. */
    const val MAX_INLINE_RECENT_TABS = 3

    fun computeSectionVisibility(
        showDragHandle: Boolean,
        hasCurrentTabOption: Boolean,
        pinCurrentTabToTop: Boolean,
        showAttachmentsHeader: Boolean,
        recentTabCount: Int,
        hasAttachmentsSection: Boolean,
        hasPinnedTools: Boolean,
        hasAccordionFileOption: Boolean,
        hasAccordionDriveOption: Boolean,
        hasAccordionTools: Boolean,
        hasAccordionModels: Boolean,
        isAccordionExpanded: Boolean
    ): FuseboxPopupSectionVisibility {
        val addTabTop = hasCurrentTabOption && pinCurrentTabToTop
        val addTabPinned = hasCurrentTabOption && !pinCurrentTabToTop
        val showRecentTabs = recentTabCount > 0
        val showPinnedSection = addTabPinned || hasPinnedTools
        val hasAnyAccordionContent = hasAccordionFileOption ||
            hasAccordionDriveOption ||
            hasAccordionTools ||
            hasAccordionModels

        return FuseboxPopupSectionVisibility(
            showDragHandle = showDragHandle,
            showAddCurrentTabTop = addTabTop,
            showCurrentTabTopDivider = addTabTop && (showAttachmentsHeader || showRecentTabs || hasAttachmentsSection),
            showAttachmentsHeader = showAttachmentsHeader,
            showRecentTabsHeader = showRecentTabs,
            showRecentTabsContainer = showRecentTabs,
            showRecentTabsDivider = showRecentTabs && (hasAttachmentsSection || showPinnedSection),
            showPinnedSectionTopDivider = hasAttachmentsSection && showPinnedSection,
            showAddCurrentTabPinned = addTabPinned,
            showPinnedToolsContainer = hasPinnedTools,
            showPinnedSectionBottomDivider = showPinnedSection && hasAnyAccordionContent,
            showMoreOptionsButton = hasAnyAccordionContent,
            showAccordionContainer = hasAnyAccordionContent && isAccordionExpanded,
            showPickFileAccordion = hasAccordionFileOption,
            showPickDriveAccordion = hasAccordionDriveOption,
            showToolsDivider = hasAccordionTools && (hasAccordionFileOption || hasAccordionDriveOption),
            showToolsHeader = hasAccordionTools,
            showModelsDivider = hasAccordionModels && (hasAccordionTools || hasAccordionFileOption || hasAccordionDriveOption),
            showModelsHeader = hasAccordionModels
        )
    }
}

/**
 * Jetpack Compose implementation of Chromium's `res/layout/fusebox_context_popup.xml`
 * (`org.chromium.chrome.browser.omnibox.fusebox.FuseboxScrollView`):
 *
 * Preserves the exact element order, dividers, headers, drag handlebar, inline recent tabs
 * container, attachments stub, pinned tools container, "More options" toggle, and expandable
 * accordion containing Files, optional Drive picker, Tools, and optional Models sections.
 */
@Composable
fun FuseboxContextPopup(
    inkColor: Color,
    subtitleColor: Color,
    dividerColor: Color,
    handleColor: Color,
    visibility: FuseboxPopupSectionVisibility,
    isAccordionExpanded: Boolean,
    onToggleAccordion: () -> Unit,
    modifier: Modifier = Modifier,
    addCurrentTabRow: (@Composable () -> Unit)? = null,
    recentTabsContent: (@Composable () -> Unit)? = null,
    attachmentsStubContent: (@Composable () -> Unit)? = null,
    pinnedToolsContent: (@Composable () -> Unit)? = null,
    accordionPickFileRow: (@Composable () -> Unit)? = null,
    accordionPickDriveRow: (@Composable () -> Unit)? = null,
    accordionToolsContent: (@Composable () -> Unit)? = null,
    accordionModelsContent: (@Composable () -> Unit)? = null
) {
    val popupPaneTitle = stringResource(R.string.accessibility_omnibox_context_popup_title)
    val attachmentsHeader = stringResource(R.string.fusebox_add_to_your_search_header)
    val recentTabsHeader = stringResource(R.string.fusebox_recent_tabs_header)
    val toolsHeader = stringResource(R.string.fusebox_tools_header)
    val modelsHeader = stringResource(R.string.fusebox_models_header)
    val moreOptionsLabel = stringResource(R.string.fusebox_more_options)

    val chevronRotation by animateFloatAsState(
        targetValue = if (isAccordionExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "fusebox_more_options_chevron"
    )

    // @+id/fusebox_scroll_view
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 4.dp, bottom = 4.dp)
            .semantics { paneTitle = popupPaneTitle }
            .testTag("fusebox_scroll_view")
    ) {
        // @+id/fusebox_drag_handle
        if (visibility.showDragHandle) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp)
                    .testTag("fusebox_drag_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(handleColor)
                )
            }
        }

        // @+id/fusebox_add_current_tab_top
        if (visibility.showAddCurrentTabTop && addCurrentTabRow != null) {
            Box(modifier = Modifier.testTag("fusebox_add_current_tab_top")) {
                addCurrentTabRow()
            }
        }
        if (visibility.showCurrentTabTopDivider) {
            FuseboxPopupDivider(
                color = dividerColor,
                testTag = "fusebox_current_tab_top_divider"
            )
        }

        // @+id/fusebox_attachments_header
        if (visibility.showAttachmentsHeader) {
            FuseboxPopupHeader(
                text = attachmentsHeader,
                color = inkColor,
                testTag = "fusebox_attachments_header",
                isPrimaryTitle = true
            )
        }

        // @+id/fusebox_attachments_stub (Gallery, Camera, Tabs quick sources)
        if (attachmentsStubContent != null) {
            Box(modifier = Modifier.testTag("fusebox_attachments_stub")) {
                attachmentsStubContent()
            }
        }

        // @+id/fusebox_recent_tabs_header + @+id/fusebox_recent_tabs_container
        if (visibility.showRecentTabsHeader && recentTabsContent != null) {
            FuseboxPopupHeader(
                text = recentTabsHeader,
                color = subtitleColor,
                testTag = "fusebox_recent_tabs_header"
            )
        }
        if (visibility.showRecentTabsContainer && recentTabsContent != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fusebox_recent_tabs_container")
            ) {
                recentTabsContent()
            }
        }
        if (visibility.showRecentTabsDivider) {
            FuseboxPopupDivider(
                color = dividerColor,
                testTag = "fusebox_recent_tabs_divider"
            )
        }

        // @+id/fusebox_pinned_section_top_divider
        if (visibility.showPinnedSectionTopDivider) {
            FuseboxPopupDivider(
                color = dividerColor,
                testTag = "fusebox_pinned_section_top_divider"
            )
        }

        // @+id/fusebox_add_current_tab_pinned
        if (visibility.showAddCurrentTabPinned && addCurrentTabRow != null) {
            Box(modifier = Modifier.testTag("fusebox_add_current_tab_pinned")) {
                addCurrentTabRow()
            }
        }

        // @+id/fusebox_pinned_tools_container
        if (visibility.showPinnedToolsContainer && pinnedToolsContent != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fusebox_pinned_tools_container")
            ) {
                pinnedToolsContent()
            }
        }

        // @+id/fusebox_pinned_section_bottom_divider
        if (visibility.showPinnedSectionBottomDivider) {
            FuseboxPopupDivider(
                color = dividerColor,
                testTag = "fusebox_pinned_section_bottom_divider"
            )
        }

        // @+id/fusebox_more_options_button
        if (visibility.showMoreOptionsButton) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(onClick = onToggleAccordion)
                    .padding(horizontal = 22.dp, vertical = 14.dp)
                    .testTag("add_more_options_toggle"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = moreOptionsLabel,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    color = inkColor,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isAccordionExpanded) "Collapse options" else "Expand options",
                    tint = inkColor,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(chevronRotation)
                )
            }
        }

        // @+id/fusebox_accordion_container
        AnimatedVisibility(
            visible = visibility.showAccordionContainer,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fusebox_accordion_container")
            ) {
                // @+id/fusebox_pick_file_button_accordion
                if (visibility.showPickFileAccordion && accordionPickFileRow != null) {
                    Box(modifier = Modifier.testTag("fusebox_pick_file_button_accordion")) {
                        accordionPickFileRow()
                    }
                }
                // @+id/fusebox_pick_drive_button_accordion
                if (visibility.showPickDriveAccordion && accordionPickDriveRow != null) {
                    Box(modifier = Modifier.testTag("fusebox_pick_drive_button_accordion")) {
                        accordionPickDriveRow()
                    }
                }
                // @+id/fusebox_tools_divider + @+id/fusebox_tools_header
                if (visibility.showToolsDivider) {
                    FuseboxPopupDivider(
                        color = dividerColor,
                        testTag = "fusebox_tools_divider"
                    )
                }
                if (visibility.showToolsHeader && accordionToolsContent != null) {
                    FuseboxPopupHeader(
                        text = toolsHeader,
                        color = subtitleColor,
                        testTag = "fusebox_tools_header"
                    )
                    accordionToolsContent()
                }
                // @+id/fusebox_models_divider + @+id/fusebox_models_header
                if (visibility.showModelsDivider) {
                    FuseboxPopupDivider(
                        color = dividerColor,
                        testTag = "fusebox_models_divider"
                    )
                }
                if (visibility.showModelsHeader && accordionModelsContent != null) {
                    FuseboxPopupHeader(
                        text = modelsHeader,
                        color = subtitleColor,
                        testTag = "fusebox_models_header"
                    )
                    accordionModelsContent()
                }
            }
        }
    }
}

@Composable
private fun FuseboxPopupHeader(
    text: String,
    color: Color,
    testTag: String,
    isPrimaryTitle: Boolean = false
) {
    Text(
        text = text,
        fontFamily = InterFontFamily,
        fontWeight = if (isPrimaryTitle) FontWeight.Medium else FontWeight.SemiBold,
        fontSize = if (isPrimaryTitle) 21.sp else 12.5.sp,
        letterSpacing = if (isPrimaryTitle) (-0.2).sp else 0.1.sp,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 22.dp,
                end = 22.dp,
                top = if (isPrimaryTitle) 2.dp else 10.dp,
                bottom = if (isPrimaryTitle) 14.dp else 4.dp
            )
            .testTag(testTag)
    )
}

@Composable
private fun FuseboxPopupDivider(
    color: Color,
    testTag: String
) {
    Spacer(modifier = Modifier.height(4.dp))
    HorizontalDivider(
        thickness = 0.8.dp,
        color = color,
        modifier = Modifier.testTag(testTag)
    )
    Spacer(modifier = Modifier.height(4.dp))
}
