package com.gravity.browser.toolbar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.gravity.browser.R
import com.gravity.browser.ui.components.TabCounterIcon

/**
 * Exact dimension tokens from Chromium's `toolbar_phone.xml` and `dimens.xml`.
 */
object ToolbarPhoneLayoutConstants {
    /** `@dimen/toolbar_height_no_shadow` */
    val ToolbarHeight: Dp = 56.dp

    /** `optional_toolbar_button_container` (`android:layout_width="52dp"`) */
    val OptionalButtonWidth: Dp = 52.dp

    /** `@style/ToolbarHoverableButton` minimum touch target */
    val ToolbarButtonSize: Dp = 48.dp

    /** `@dimen/location_bar_start_padding` */
    val LocationBarStartPadding: Dp = 8.dp

    /** `@dimen/location_bar_end_padding` */
    val LocationBarEndPadding: Dp = 4.dp

    /** Width threshold where both Home and Back buttons remain visible together. */
    const val DUAL_START_BUTTONS_MIN_WIDTH_DP = 420f
}

/**
 * Visibility decision for the start-side `home_button` and `back_button` matching
 * `toolbar_phone.xml` while preserving readable URL pill width on compact phones.
 */
data class ToolbarStartButtonVisibility(
    val showHomeButton: Boolean,
    val showBackButton: Boolean
)

/**
 * Pure Kotlin layout helper for `toolbar_phone.xml`.
 */
object ToolbarPhoneLayoutRules {
    fun resolveStartButtons(
        availableWidthDp: Float,
        wantsHomeButton: Boolean,
        wantsBackButton: Boolean
    ): ToolbarStartButtonVisibility {
        if (!wantsHomeButton && !wantsBackButton) {
            return ToolbarStartButtonVisibility(showHomeButton = false, showBackButton = false)
        }
        if (availableWidthDp >= ToolbarPhoneLayoutConstants.DUAL_START_BUTTONS_MIN_WIDTH_DP) {
            return ToolbarStartButtonVisibility(
                showHomeButton = wantsHomeButton,
                showBackButton = wantsBackButton
            )
        }
        // On compact widths (< 420dp), prioritize Back during active history navigation so
        // LocationBarPhone never shrinks into an unreadable stub.
        return if (wantsBackButton) {
            ToolbarStartButtonVisibility(showHomeButton = false, showBackButton = true)
        } else {
            ToolbarStartButtonVisibility(showHomeButton = wantsHomeButton, showBackButton = false)
        }
    }
}

/**
 * Jetpack Compose implementation of Chromium's `res/layout/toolbar_phone.xml`:
 *
 * - Root `ToolbarPhone` (`56.dp` height / minHeight)
 * - `@+id/home_button` (`HomeButton`, start, `visibility=gone` unless enabled, anchored dropdown menu)
 * - `@+id/back_button` (`ChromeImageButton`, start, `visibility=gone` unless enabled)
 * - `@+id/location_bar_background_view` (full-bounds backdrop layer behind toolbar slots)
 * - `@+id/location_bar` (`LocationBarPhone`, `weight(1f)` with start/end padding)
 * - `@+id/toolbar_buttons` (end `Row`):
 *     - `@+id/optional_button_stub` / `optional_toolbar_button_container` (`52.dp` width)
 *     - `@+id/tab_switcher_button` (`ToggleTabStackButton` with live `TabCounterIcon` + quick menu)
 *     - `@layout/menu_button` (`MoreVert`)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolbarPhoneLayout(
    backgroundColor: Color,
    iconTint: Color,
    tabCount: Int,
    modifier: Modifier = Modifier,
    locationBarBackgroundColor: Color = Color.Transparent,
    applyStatusBarsPadding: Boolean = true,
    showHomeButton: Boolean = false,
    showBackButton: Boolean = false,
    showTabSwitcherButton: Boolean = true,
    onHomeClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onOpenTabsClick: () -> Unit = {},
    onNewTabClick: (() -> Unit)? = null,
    onMenuClick: () -> Unit = {},
    homeButtonTestTag: String = "toolbar_home_button",
    backButtonTestTag: String = "toolbar_back_button",
    tabSwitcherTestTag: String = "toolbar_tab_switcher_button",
    menuButtonTestTag: String = "toolbar_menu_button",
    optionalButton: (@Composable () -> Unit)? = null,
    locationBarContent: @Composable BoxScope.() -> Unit,
    contentBelow: (@Composable () -> Unit)? = null
) {
    val homeDesc = stringResource(R.string.cd_nav_home)
    val backDesc = stringResource(R.string.cd_back)
    val tabsDesc = stringResource(R.string.cd_nav_tabs)
    val moreDesc = stringResource(R.string.cd_more_options)
    val goHomeLabel = stringResource(R.string.menu_go_home)
    val newTabLabel = stringResource(R.string.menu_new_tab)
    val openTabsLabel = stringResource(R.string.menu_open_tabs)

    var showHomeMenu by remember { mutableStateOf(false) }
    var showTabSwitcherMenu by remember { mutableStateOf(false) }

    Surface(
        color = backgroundColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
                    .heightIn(min = ToolbarPhoneLayoutConstants.ToolbarHeight)
                    .height(ToolbarPhoneLayoutConstants.ToolbarHeight)
            ) {
                val startButtons = ToolbarPhoneLayoutRules.resolveStartButtons(
                    availableWidthDp = maxWidth.value,
                    wantsHomeButton = showHomeButton,
                    wantsBackButton = showBackButton
                )

                // @+id/location_bar_background_view
                if (locationBarBackgroundColor != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(locationBarBackgroundColor)
                            .testTag("toolbar_location_bar_background_view")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // @+id/home_button (start, anchored dropdown menu on long-press)
                    AnimatedVisibility(
                        visible = startButtons.showHomeButton,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val interactionSource = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(ToolbarPhoneLayoutConstants.ToolbarButtonSize)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = ripple(bounded = true, radius = 20.dp),
                                        role = Role.Button,
                                        onClick = onHomeClick,
                                        onLongClick = { showHomeMenu = true }
                                    )
                                    .testTag(homeButtonTestTag)
                                    .semantics { contentDescription = homeDesc },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Home,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showHomeMenu,
                                onDismissRequest = { showHomeMenu = false },
                                offset = DpOffset(0.dp, 4.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text(goHomeLabel) },
                                    onClick = {
                                        showHomeMenu = false
                                        onHomeClick()
                                    }
                                )
                                if (onNewTabClick != null) {
                                    DropdownMenuItem(
                                        text = { Text(newTabLabel) },
                                        onClick = {
                                            showHomeMenu = false
                                            onNewTabClick()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // @+id/back_button (start)
                    AnimatedVisibility(
                        visible = startButtons.showBackButton,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(ToolbarPhoneLayoutConstants.ToolbarButtonSize)
                                .testTag(backButtonTestTag)
                                .semantics { contentDescription = backDesc }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // @+id/location_bar (LocationBarPhone)
                    val startPad = if (!startButtons.showHomeButton && !startButtons.showBackButton) {
                        ToolbarPhoneLayoutConstants.LocationBarStartPadding
                    } else {
                        0.dp
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(
                                start = startPad,
                                end = ToolbarPhoneLayoutConstants.LocationBarEndPadding
                            )
                            .testTag("toolbar_location_bar"),
                        contentAlignment = Alignment.CenterStart,
                        content = locationBarContent
                    )

                    // @+id/toolbar_buttons (end LinearLayout)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("toolbar_buttons")
                    ) {
                        // @+id/optional_button_stub -> optional_toolbar_button_container (52dp)
                        if (optionalButton != null) {
                            Box(
                                modifier = Modifier
                                    .width(ToolbarPhoneLayoutConstants.OptionalButtonWidth)
                                    .height(ToolbarPhoneLayoutConstants.ToolbarHeight)
                                    .testTag("optional_toolbar_button_container"),
                                contentAlignment = Alignment.Center
                            ) {
                                optionalButton()
                            }
                        }

                        // @+id/tab_switcher_button (ToggleTabStackButton)
                        if (showTabSwitcherButton) {
                            Box(contentAlignment = Alignment.Center) {
                                val interactionSource = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .size(ToolbarPhoneLayoutConstants.ToolbarButtonSize)
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            interactionSource = interactionSource,
                                            indication = ripple(bounded = true, radius = 20.dp),
                                            role = Role.Button,
                                            onClick = onOpenTabsClick,
                                            onLongClick = { showTabSwitcherMenu = true }
                                        )
                                        .testTag(tabSwitcherTestTag)
                                        .semantics { contentDescription = tabsDesc },
                                    contentAlignment = Alignment.Center
                                ) {
                                    TabCounterIcon(
                                        tabCount = tabCount,
                                        tint = iconTint
                                    )
                                }
                                DropdownMenu(
                                    expanded = showTabSwitcherMenu,
                                    onDismissRequest = { showTabSwitcherMenu = false },
                                    offset = DpOffset(0.dp, 4.dp)
                                ) {
                                    if (onNewTabClick != null) {
                                        DropdownMenuItem(
                                            text = { Text(newTabLabel) },
                                            onClick = {
                                                showTabSwitcherMenu = false
                                                onNewTabClick()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(openTabsLabel) },
                                        onClick = {
                                            showTabSwitcherMenu = false
                                            onOpenTabsClick()
                                        }
                                    )
                                }
                            }
                        }

                        // @layout/menu_button
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier
                                .size(ToolbarPhoneLayoutConstants.ToolbarButtonSize)
                                .testTag(menuButtonTestTag)
                                .semantics { contentDescription = moreDesc }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            contentBelow?.invoke()
        }
    }
}
