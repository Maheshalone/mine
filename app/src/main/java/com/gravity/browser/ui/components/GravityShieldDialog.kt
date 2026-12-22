package com.gravity.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.ui.theme.InterFontFamily

/* ==================== Exact Gravity Shield Tokens ==================== */

private val ShieldGreen = Color(0xFF0AA047)
private val ShieldGreenText = Color(0xFF078C3D)
private val ShieldGreenPillBg = Color(0xFFDCFCE7)
private val ShieldPausedBg = Color(0xFFFEE2E2)
private val ShieldPausedText = Color(0xFFB91C1C)
private val ShieldInk = Color(0xFF171C1F)
private val ShieldSubtleInk = Color(0xFF434B4E)
private val ShieldTileBg = Color(0xFFF3F6F9)
private val ShieldDivider = Color(0xFFE6EAED)
private val ShieldSwitchTrackOn = Color(0xFFA7CFD7)
private val ShieldSwitchThumbOn = Color(0xFF006473)
private val ShieldSwitchTrackOff = Color(0xFFD6DCE0)
private val ShieldSwitchThumbOff = Color(0xFF6B7377)

/**
 * Pixel-exact Gravity Shield popup dialog triggered from the 3-dot overflow menu.
 * Displays real blocked ad/tracker counts, per-page counter, EasyList/EasyPrivacy rule
 * count, live toggles, and "Update Lists" action.
 */
@Composable
fun GravityShieldDialogOverlay(
    visible: Boolean,
    siteDomain: String,
    shieldEnabled: Boolean,
    blockAds: Boolean,
    blockTrackers: Boolean,
    cosmeticHiding: Boolean,
    adsBlocked: Int,
    trackersBlocked: Int,
    pageBlocked: Int,
    activeRulesLabel: String,
    updatedAgoLabel: String,
    isUpdating: Boolean,
    onDismiss: () -> Unit,
    onToggleShield: (Boolean) -> Unit,
    onToggleAds: (Boolean) -> Unit,
    onToggleTrackers: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onUpdateLists: () -> Unit
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(170)),
            exit = fadeOut(tween(140))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("gravity_shield_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(170)) + scaleIn(initialScale = 0.94f, animationSpec = tween(190)),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.95f, animationSpec = tween(140)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("gravity_shield_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    // Header row: "Gravity Shield" + master switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = ShieldInk)) { append("Gravity ") }
                                    withStyle(SpanStyle(color = ShieldGreen)) { append("Shield") }
                                },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 25.sp,
                                letterSpacing = (-0.4).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = siteDomain.ifBlank { "newtab" },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.5.sp,
                                color = ShieldSubtleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GravityTealToggle(
                            checked = shieldEnabled,
                            contentDesc = "Toggle Gravity Shield",
                            testTag = "shield_master_switch",
                            onToggle = { onToggleShield(!shieldEnabled) }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Status pill: "• SHIELD UP — PROTECTING"
                    val pillBg = if (shieldEnabled) ShieldGreenPillBg else ShieldPausedBg
                    val pillFg = if (shieldEnabled) ShieldGreenText else ShieldPausedText
                    val pillDot = if (shieldEnabled) ShieldGreen else Color(0xFFDC2626)
                    val pillLabel = if (shieldEnabled) "SHIELD UP — PROTECTING" else "SHIELD DOWN — PAUSED"

                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("shield_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(pillDot)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = pillLabel,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.25.sp,
                                color = pillFg
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2x2 live stat grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShieldStatCard(
                            value = adsBlocked.toString(),
                            label = "Ads Blocked",
                            modifier = Modifier.weight(1f)
                        )
                        ShieldStatCard(
                            value = trackersBlocked.toString(),
                            label = "Trackers Blocked",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShieldStatCard(
                            value = pageBlocked.toString(),
                            label = "This Page",
                            modifier = Modifier.weight(1f)
                        )
                        ShieldStatCard(
                            value = activeRulesLabel,
                            label = "Active Rules",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(thickness = 0.8.dp, color = ShieldDivider)
                    Spacer(modifier = Modifier.height(6.dp))

                    // 3 Filter toggles
                    ShieldToggleRow(
                        title = "Block Ads (EasyList)",
                        checked = blockAds && shieldEnabled,
                        enabled = shieldEnabled,
                        testTag = "shield_ads_switch",
                        onToggle = { onToggleAds(!blockAds) }
                    )
                    ShieldToggleRow(
                        title = "Block Trackers (EasyPrivacy)",
                        checked = blockTrackers && shieldEnabled,
                        enabled = shieldEnabled,
                        testTag = "shield_trackers_switch",
                        onToggle = { onToggleTrackers(!blockTrackers) }
                    )
                    ShieldToggleRow(
                        title = "Cosmetic Element Hiding",
                        checked = cosmeticHiding && shieldEnabled,
                        enabled = shieldEnabled,
                        testTag = "shield_cosmetic_switch",
                        onToggle = { onToggleCosmetic(!cosmeticHiding) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isUpdating) "Updating filter lists..." else "Filter lists updated $updatedAgoLabel",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = ShieldSubtleInk
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Bottom buttons: "Update Lists" (green) & "Done" (soft gray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onUpdateLists,
                            enabled = !isUpdating,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShieldGreen,
                                contentColor = Color.White,
                                disabledContainerColor = ShieldGreen.copy(alpha = 0.65f),
                                disabledContentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("shield_update_lists_button")
                        ) {
                            if (isUpdating) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "Update Lists",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShieldTileBg,
                                contentColor = ShieldInk
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("shield_done_button")
                        ) {
                            Text(
                                text = "Done",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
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
private fun ShieldStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ShieldTileBg,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = value,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                color = ShieldGreen
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                color = ShieldSubtleInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShieldToggleRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(enabled = enabled, role = Role.Switch, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.5.sp,
            color = if (enabled) ShieldInk else ShieldSubtleInk.copy(alpha = 0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        GravityTealToggle(
            checked = checked,
            enabled = enabled,
            contentDesc = title,
            testTag = testTag,
            onToggle = onToggle
        )
    }
}

@Composable
private fun GravityTealToggle(
    checked: Boolean,
    enabled: Boolean = true,
    contentDesc: String,
    testTag: String,
    onToggle: () -> Unit
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = tween(durationMillis = 150),
        label = "shield_toggle_thumb"
    )
    val trackColor = when {
        !enabled -> ShieldSwitchTrackOff.copy(alpha = 0.55f)
        checked -> ShieldSwitchTrackOn
        else -> ShieldSwitchTrackOff
    }
    val thumbColor = when {
        !enabled -> ShieldSwitchThumbOff.copy(alpha = 0.55f)
        checked -> ShieldSwitchThumbOn
        else -> ShieldSwitchThumbOff
    }

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = onToggle
            )
            .semantics { contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(trackColor)
            )
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
