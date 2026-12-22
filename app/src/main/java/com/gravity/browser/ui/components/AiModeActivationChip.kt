package com.gravity.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.omnibox.AiModeButtonState
import com.gravity.browser.omnibox.AiModeButtonStateDef
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Native Chromium-styled AI Mode activation chip driven exclusively by the derived
 * [AiModeButtonState] value:
 * - [AiModeButtonState.HIDDEN]: Not rendered
 * - [AiModeButtonState.VISIBLE_INACTIVE]: Unpressed pill ("AI Mode"); tap enters AI Mode
 * - [AiModeButtonState.VISIBLE_ACTIVE]: Pressed tonal pill ("AI Mode ×"); tap returns to search
 * - [AiModeButtonState.VISIBLE_ACTIVE_SEND]: Active blue send arrow button; tap submits AI query
 * - [AiModeButtonState.VISIBLE_INACTIVE_SEND]: Unpressed pill with send arrow; tap enters AI Mode & submits
 */
@Composable
fun AiModeActivationChip(
    @AiModeButtonStateDef state: Int,
    isIncognito: Boolean = false,
    isCompact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state != AiModeButtonState.HIDDEN

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier
    ) {
        val activeBlue = if (isIncognito) Color(0xFF8AB4F8) else Color(0xFF0B57D0)
        val activeBg = if (isIncognito) Color(0xFF283A52) else Color(0xFFD3E3FD)
        val activeContent = if (isIncognito) Color(0xFFD2E3FC) else Color(0xFF041E49)
        val inactiveBg = if (isIncognito) Color(0xFF353940) else Color(0xFFE7ECF0)
        val inactiveBorder = if (isIncognito) Color(0xFF4A505A) else Color(0xFFD5DCE2)
        val inactiveContent = if (isIncognito) Color(0xFFE8EAED) else Color(0xFF1F1F1F)

        when (state) {
            AiModeButtonState.VISIBLE_ACTIVE_SEND -> {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(activeBlue)
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = "Send in AI Mode" }
                        .testTag("omnibox_ai_mode_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = if (isIncognito) Color(0xFF102A4C) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AiModeButtonState.VISIBLE_INACTIVE_SEND -> {
                Surface(
                    color = inactiveBg,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, inactiveBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = "Ask in AI Mode and submit" }
                        .testTag("omnibox_ai_mode_button")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = if (isCompact) 8.dp else 9.dp,
                            end = if (isCompact) 7.dp else 8.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SparkleSearchIcon(tint = inactiveContent, size = 16.dp)
                        if (!isCompact) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "AI",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = inactiveContent
                            )
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = inactiveContent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            AiModeButtonState.VISIBLE_ACTIVE -> {
                Surface(
                    color = activeBg,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, activeBlue.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = "Exit AI Mode" }
                        .testTag("omnibox_ai_mode_button")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = if (isCompact) 8.dp else 10.dp,
                            end = if (isCompact) 6.dp else 7.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SparkleSearchIcon(tint = activeContent, size = 16.dp)
                        if (!isCompact) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "AI Mode",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = activeContent
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = activeContent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            AiModeButtonState.VISIBLE_INACTIVE -> {
                Surface(
                    color = inactiveBg,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, inactiveBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = "Enter AI Mode" }
                        .testTag("omnibox_ai_mode_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isCompact) 9.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SparkleSearchIcon(tint = inactiveContent, size = 16.dp)
                        if (!isCompact) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "AI Mode",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = inactiveContent
                            )
                        }
                    }
                }
            }
        }
    }
}
