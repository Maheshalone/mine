package com.gravity.browser.ui.components

import android.net.http.SslCertificate
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.HistoryVisit
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val SheetSurface = Color(0xFFFDFEFE)
private val SheetHairline = Color(0xFFE5E9EC)
private val SheetInk = Color(0xFF171C1F)
private val SheetSubtitle = Color(0xFF3C4447)
private val SheetTeal = Color(0xFF016877)
private val SheetWarnRed = Color(0xFFB3261E)
private val SheetScrim = Color(0x66000000)
private val HistoryCircleBg = Color(0xFFF1F3F6)
private val HistoryRemoveBg = Color(0xFF34373B)

private enum class SiteControlsPage {
    MAIN,
    SECURITY,
    COOKIES,
    HISTORY
}

/**
 * Real working Chromium Site controls top sheet matching:
 * - Main view (image_28717432.png): domain header, Security, Cookies and site data, Last visited
 * - Security sub-view (image_7cad8afb.png): real SSL connection check + Certificate details dialog
 * - Cookies & site data sub-view (image_eff00638.png): real WebStorage/CookieManager size + per-site clear
 * - History sub-view (image_917990b1.png): live domain-filtered visit history grouped by Today/Yesterday
 */
@Composable
fun SiteControlsOverlay(
    visible: Boolean,
    currentUrl: String,
    webView: WebView?,
    historyItems: List<HistoryVisit>,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenPrivacySettings: () -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onSiteDataCleared: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember(visible) { mutableStateOf(SiteControlsPage.MAIN) }
    var showCertDialog by remember(visible) { mutableStateOf(false) }
    var storedBytes by remember(visible, currentUrl) { mutableLongStateOf(0L) }

    val isWebPage = currentUrl.startsWith("https://") || currentUrl.startsWith("http://")
    val isSecure = currentUrl.startsWith("https://")
    val origin = remember(currentUrl) { extractOrigin(currentUrl) }
    val domain = remember(currentUrl) {
        if (!isWebPage) "New tab"
        else currentUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
            .substringBefore("?")
            .ifBlank { "Site" }
    }

    val siteHistory = remember(historyItems, domain, isWebPage) {
        if (!isWebPage) historyItems
        else historyItems.filter {
            val hDomain = it.domain.removePrefix("www.")
            hDomain.equals(domain, ignoreCase = true) || hDomain.endsWith(".$domain", ignoreCase = true)
        }
    }

    val lastVisitedLabel = remember(siteHistory) {
        formatLastVisited(siteHistory.firstOrNull()?.timestampMs)
    }

    val certificate: SslCertificate? = remember(visible, webView, currentUrl) {
        if (isSecure) webView?.certificate else null
    }

    // Query real WebStorage usage + CookieManager cookie bytes for the current origin
    LaunchedEffect(visible, origin, page) {
        if (!visible || !isWebPage) {
            storedBytes = 0L
            return@LaunchedEffect
        }
        val cookieBytes = runCatching {
            CookieManager.getInstance().getCookie(currentUrl)?.toByteArray()?.size?.toLong() ?: 0L
        }.getOrDefault(0L)
        storedBytes = cookieBytes
        if (origin.isNotBlank()) {
            runCatching {
                WebStorage.getInstance().getUsageForOrigin(origin) { usage ->
                    storedBytes = usage + cookieBytes
                }
            }
        }
    }

    if (visible) {
        BackHandler {
            if (showCertDialog) {
                showCertDialog = false
            } else if (page != SiteControlsPage.MAIN) {
                page = SiteControlsPage.MAIN
            } else {
                onDismiss()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        androidx.compose.animation.AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120))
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
                    .testTag("site_controls_scrim")
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(220)) + fadeIn(tween(150)),
            exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(180)) + fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("site_controls_sheet"),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                color = SheetSurface,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    // Shared centered favicon + domain header across all 4 views
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isWebPage && domain.contains("google.com")) {
                            GoogleGIcon(size = 18.dp)
                        } else if (isWebPage) {
                            SubcomposeAsyncImage(
                                model = BrowserStaticContent.faviconUrl(domain, 64),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape),
                                error = {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(HistoryCircleBg)
                                    )
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = domain,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 18.sp,
                            color = SheetInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    when (page) {
                        SiteControlsPage.MAIN -> {
                            SiteControlsMainView(
                                isWebPage = isWebPage,
                                isSecure = isSecure,
                                lastVisitedLabel = lastVisitedLabel,
                                onSecurityClick = { page = SiteControlsPage.SECURITY },
                                onCookiesClick = { page = SiteControlsPage.COOKIES },
                                onHistoryClick = { page = SiteControlsPage.HISTORY }
                            )
                        }

                        SiteControlsPage.SECURITY -> {
                            SiteControlsSecurityView(
                                isWebPage = isWebPage,
                                isSecure = isSecure,
                                onBack = { page = SiteControlsPage.MAIN },
                                onLearnMore = {
                                    onDismiss()
                                    onOpenUrl("https://support.google.com/chrome/answer/95617")
                                },
                                onCertificateClick = { showCertDialog = true }
                            )
                        }

                        SiteControlsPage.COOKIES -> {
                            SiteControlsCookiesView(
                                storedBytes = storedBytes,
                                canDelete = isWebPage,
                                onBack = { page = SiteControlsPage.MAIN },
                                onOpenSettings = {
                                    onDismiss()
                                    onOpenPrivacySettings()
                                },
                                onClearSiteData = {
                                    clearOriginData(currentUrl, origin, webView)
                                    storedBytes = 0L
                                    onSiteDataCleared(domain)
                                }
                            )
                        }

                        SiteControlsPage.HISTORY -> {
                            SiteControlsHistoryView(
                                visits = siteHistory,
                                onBack = { page = SiteControlsPage.MAIN },
                                onOpenVisit = { visit ->
                                    onDismiss()
                                    onOpenUrl(visit.url)
                                },
                                onRemoveVisit = onRemoveHistoryItem
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    if (showCertDialog) {
        SslCertificateDialog(
            domain = domain,
            isSecure = isSecure,
            certificate = certificate,
            onDismiss = { showCertDialog = false }
        )
    }
}

/* ==================== 1. Main View (image_28717432.png) ==================== */

@Composable
private fun SiteControlsMainView(
    isWebPage: Boolean,
    isSecure: Boolean,
    lastVisitedLabel: String,
    onSecurityClick: () -> Unit,
    onCookiesClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onSecurityClick)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("site_controls_security_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (!isWebPage || isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = null,
                tint = if (isWebPage && !isSecure) SheetWarnRed else SheetInk,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(24.dp))
            Text(
                text = when {
                    !isWebPage -> "Internal browser page"
                    isSecure -> "Connection is secure"
                    else -> "Connection is not secure"
                },
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                color = SheetInk
            )
        }

        HorizontalDivider(thickness = 0.7.dp, color = SheetHairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onCookiesClick)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("site_controls_cookies_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Cookie,
                contentDescription = null,
                tint = SheetInk,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(24.dp))
            Text(
                text = "Cookies and site data",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                color = SheetInk
            )
        }

        HorizontalDivider(thickness = 0.7.dp, color = SheetHairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onHistoryClick)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("site_controls_history_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = SheetInk,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(24.dp))
            Text(
                text = lastVisitedLabel,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                color = SheetInk
            )
        }
    }
}

/* ==================== 2. Security Sub-View (image_7cad8afb.png) ==================== */

@Composable
private fun SiteControlsSecurityView(
    isWebPage: Boolean,
    isSecure: Boolean,
    onBack: () -> Unit,
    onLearnMore: () -> Unit,
    onCertificateClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SubPageTitleRow(title = "Security", onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (!isWebPage || isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = null,
                tint = if (isWebPage && !isSecure) SheetWarnRed else SheetInk,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
            Spacer(modifier = Modifier.width(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        !isWebPage -> "Internal browser page"
                        isSecure -> "Connection is secure"
                        else -> "Connection is not secure"
                    },
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.5.sp,
                    color = SheetInk
                )
                Spacer(modifier = Modifier.height(6.dp))
                val desc = buildAnnotatedString {
                    if (!isWebPage) {
                        append("You are viewing a local Gravity page on this device. No information is sent over the network.")
                    } else if (isSecure) {
                        append("Your information (for example, passwords or credit card numbers) is private when it is sent to this site. ")
                    } else {
                        append("You should not enter any sensitive information on this site because it could be stolen by attackers. ")
                    }
                    if (isWebPage) {
                        withStyle(
                            SpanStyle(
                                color = SheetTeal,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append("Learn more")
                        }
                    }
                }
                Text(
                    text = desc,
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = SheetSubtitle,
                    modifier = if (isWebPage) {
                        Modifier.clickable(role = Role.Button, onClick = onLearnMore)
                    } else Modifier
                )
            }
        }

        if (isWebPage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onCertificateClick)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .testTag("site_controls_cert_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = SheetInk,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(24.dp))
                Text(
                    text = "Certificate details",
                    fontFamily = InterFontFamily,
                    fontSize = 16.5.sp,
                    color = SheetInk,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "View certificate",
                    tint = SheetInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/* ==================== 3. Cookies & Site Data Sub-View (image_eff00638.png) ==================== */

@Composable
private fun SiteControlsCookiesView(
    storedBytes: Long,
    canDelete: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearSiteData: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SubPageTitleRow(title = "Cookies and site data", onBack = onBack)

        val bodyText = buildAnnotatedString {
            append("Cookies and other site data are used to remember you, for example, to sign you in or to personalise ads. To manage cookies for all sites, see ")
            withStyle(
                SpanStyle(
                    color = SheetTeal,
                    textDecoration = TextDecoration.Underline
                )
            ) {
                append("Settings")
            }
            append(".")
        }

        Text(
            text = bodyText,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = SheetSubtitle,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpenSettings)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Storage,
                contentDescription = null,
                tint = SheetInk,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(22.dp))
            Text(
                text = "${formatByteSize(storedBytes)} stored data",
                fontFamily = InterFontFamily,
                fontSize = 16.sp,
                color = SheetInk,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClearSiteData,
                enabled = canDelete,
                modifier = Modifier
                    .semantics { contentDescription = "Delete site data" }
                    .testTag("site_controls_delete_cookies_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = if (canDelete) SheetTeal else SheetSubtitle.copy(alpha = 0.4f),
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

/* ==================== 4. Site History Sub-View (image_917990b1.png) ==================== */

@Composable
private fun SiteControlsHistoryView(
    visits: List<HistoryVisit>,
    onBack: () -> Unit,
    onOpenVisit: (HistoryVisit) -> Unit,
    onRemoveVisit: (String) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val todayStr = remember { dateFmt.format(Date()) }
    val yesterdayStr = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        dateFmt.format(cal.time)
    }

    val grouped = remember(visits, todayStr, yesterdayStr) {
        visits.groupBy { visit ->
            val day = dateFmt.format(Date(visit.timestampMs))
            when (day) {
                todayStr -> "Today - $day"
                yesterdayStr -> "Yesterday - $day"
                else -> day
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SubPageTitleRow(title = "History", onBack = onBack)

        if (grouped.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 44.dp, horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No history recorded for this site yet.",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = SheetSubtitle
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                grouped.forEach { (dateLabel, entries) ->
                    item(key = "sc_hdr_$dateLabel") {
                        Text(
                            text = dateLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.5.sp,
                            color = SheetSubtitle,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)
                        )
                    }
                    items(entries, key = { it.id }) { visit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onOpenVisit(visit) }
                                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(HistoryCircleBg),
                                contentAlignment = Alignment.Center
                            ) {
                                if (visit.domain.contains("google.com")) {
                                    GoogleGIcon(size = 19.dp)
                                } else {
                                    SubcomposeAsyncImage(
                                        model = BrowserStaticContent.faviconUrl(visit.domain, 64),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape),
                                        error = {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(SheetSubtitle.copy(alpha = 0.25f))
                                            )
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = visit.title,
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    color = SheetInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = visit.domain,
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    color = SheetSubtitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onRemoveVisit(visit.id) },
                                modifier = Modifier.semantics {
                                    contentDescription = "Remove ${visit.title}"
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(HistoryRemoveBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(8.5.dp)) {
                                        val sw = size.width * 0.2f
                                        drawLine(Color.White, Offset(0f, 0f), Offset(size.width, size.height), sw, StrokeCap.Round)
                                        drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), sw, StrokeCap.Round)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ==================== Shared Helpers & Real SSL Cert Dialog ==================== */

@Composable
private fun SubPageTitleRow(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 20.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.semantics { contentDescription = "Back" }
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = SheetInk,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            color = SheetInk
        )
    }
}

@Composable
private fun SslCertificateDialog(
    domain: String,
    isSecure: Boolean,
    certificate: SslCertificate?,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetSurface,
        title = {
            Text(
                text = "Certificate details",
                fontFamily = PlusJakartaSansFamily,
                color = SheetInk
            )
        },
        text = {
            if (!isSecure || certificate == null) {
                Text(
                    text = if (!isSecure) {
                        "This site is using an unencrypted HTTP connection and has no TLS certificate."
                    } else {
                        "Certificate details are not available yet for $domain."
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = SheetSubtitle
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CertFieldRow("Issued to", certificate.issuedTo.cName.ifBlank { domain })
                    if (certificate.issuedTo.oName.isNotBlank()) {
                        CertFieldRow("Organization", certificate.issuedTo.oName)
                    }
                    CertFieldRow("Issued by", certificate.issuedBy.cName.ifBlank { certificate.issuedBy.oName.ifBlank { "Certificate Authority" } })
                    CertFieldRow("Valid from", dateFmt.format(certificate.validNotBeforeDate))
                    CertFieldRow("Valid until", dateFmt.format(certificate.validNotAfterDate))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SheetTeal, fontWeight = FontWeight.Medium)
            }
        }
    )
}

@Composable
private fun CertFieldRow(label: String, value: String) {
    Column {
        Text(label, fontFamily = InterFontFamily, fontSize = 12.sp, color = SheetSubtitle)
        Text(value, fontFamily = InterFontFamily, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = SheetInk)
    }
}

private fun extractOrigin(url: String): String = runCatching {
    val uri = URI(url)
    if (uri.scheme != null && uri.host != null) {
        val portPart = if (uri.port > 0) ":${uri.port}" else ""
        "${uri.scheme}://${uri.host}$portPart"
    } else ""
}.getOrDefault("")

private fun clearOriginData(url: String, origin: String, webView: WebView?) {
    runCatching {
        if (origin.isNotBlank()) {
            WebStorage.getInstance().deleteOrigin(origin)
        }
        val cm = CookieManager.getInstance()
        val existing = cm.getCookie(url).orEmpty()
        if (existing.isNotBlank()) {
            existing.split(";").forEach { pair ->
                val name = pair.substringBefore("=").trim()
                if (name.isNotEmpty()) {
                    cm.setCookie(url, "$name=; Max-Age=0; path=/")
                }
            }
            cm.flush()
        }
        webView?.clearCache(false)
    }
}

private fun formatByteSize(bytes: Long): String = when {
    bytes <= 0L -> "0 B"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
}

private fun formatLastVisited(timestampMs: Long?): String {
    if (timestampMs == null) return "Not visited yet"
    val dateFmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    val target = dateFmt.format(Date(timestampMs))
    val today = dateFmt.format(Date())
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterday = dateFmt.format(cal.time)
    return when (target) {
        today -> "Last visited today"
        yesterday -> "Last visited yesterday"
        else -> "Last visited ${SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(timestampMs))}"
    }
}
