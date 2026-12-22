package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.SearchEngineIconKind
import com.gravity.browser.model.SearchEngineItem
import com.gravity.browser.ui.components.GoogleGIcon
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily

/* ==================== Exact Sampled Tokens from image_03d82ca0.png ==================== */

internal val ChromiumSettingsBg = Color(0xFFE3E8EB)
internal val ChromiumSettingsCardBg = Color(0xFFF5FAFD)
internal val ChromiumSettingsInk = Color(0xFF171C1F)
internal val ChromiumSettingsSubtitle = Color(0xFF434B4E)
internal val ChromiumSettingsSectionInk = Color(0xFF3C4447)
internal val ChromiumSettingsTeal = Color(0xFF016877)
private val UnselectedRadioInk = Color(0xFF444746)
private val BraveOrange = Color(0xFFFF4200)
private val BingBlue = Color(0xFF0B6BD6)
private val EcosiaLimeBg = Color(0xFFD8EB80)
private val EcosiaTreeDark = Color(0xFF1B3A18)
private val DuckRingOrange = Color(0xFFDE5833)
private val DuckBowGreen = Color(0xFF65BC46)
private val DuckBeakGold = Color(0xFFFCC934)

/**
 * Pixel-exact Search engine screen matching image_03d82ca0.png, wired directly to
 * persisted BrowserStateHolder search engine selection and custom site search engines.
 */
@Composable
fun SearchEngineScreen(
    searchEngines: List<SearchEngineItem>,
    selectedEngineId: String,
    onSelectEngine: (SearchEngineItem) -> Unit,
    onOpenManageEngines: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var showHelpDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChromiumSettingsBg)
            .navigationBarsPadding()
            .testTag("search_engine_screen")
    ) {
        ChromiumSettingsTopBar(
            title = "Search engine",
            onBack = onBack,
            onHelpClick = { showHelpDialog = true },
            backTestTag = "search_engine_back_button"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp)
        ) {
            item(key = "engines_group") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    searchEngines.forEachIndexed { index, engine ->
                        val isFirst = index == 0
                        val isLast = index == searchEngines.lastIndex
                        val shape = RoundedCornerShape(
                            topStart = if (isFirst) 24.dp else 6.dp,
                            topEnd = if (isFirst) 24.dp else 6.dp,
                            bottomStart = if (isLast) 24.dp else 6.dp,
                            bottomEnd = if (isLast) 24.dp else 6.dp
                        )
                        val isSelected = engine.id == selectedEngineId

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .clickable(role = Role.RadioButton) { onSelectEngine(engine) }
                                .testTag("search_engine_${engine.id}"),
                            shape = shape,
                            color = ChromiumSettingsCardBg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SearchEngineLogo(engine = engine, size = 30.dp)
                                }
                                Spacer(modifier = Modifier.width(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = engine.name,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 16.5.sp,
                                        lineHeight = 22.sp,
                                        color = ChromiumSettingsInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = engine.domain,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp,
                                        color = ChromiumSettingsSubtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                ChromiumRadioIndicator(selected = isSelected)
                            }
                        }
                    }
                }
            }

            item(key = "manage_gap") {
                Spacer(modifier = Modifier.height(14.dp))
            }

            item(key = "manage_card") {
                val manageShape = RoundedCornerShape(24.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(manageShape)
                        .clickable(role = Role.Button, onClick = onOpenManageEngines)
                        .testTag("manage_search_engines_button"),
                    shape = manageShape,
                    color = ChromiumSettingsCardBg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Manage search engines and\nsite search",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.5.sp,
                            lineHeight = 22.sp,
                            color = ChromiumSettingsInk,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        ChevronRightIcon(tint = ChromiumSettingsInk, size = 18.dp)
                    }
                }
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = ChromiumSettingsCardBg,
            title = {
                Text(
                    text = "Search engine",
                    fontFamily = PlusJakartaSansFamily,
                    color = ChromiumSettingsInk
                )
            },
            text = {
                Text(
                    text = "The selected search engine is used automatically whenever you type a search query in the address bar or New Tab search box. Your choice is saved on this device.",
                    fontFamily = InterFontFamily,
                    color = ChromiumSettingsSubtitle
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Got it", color = ChromiumSettingsTeal, fontWeight = FontWeight.Medium)
                }
            }
        )
    }
}

/**
 * Working sub-screen to add, delete, and choose default/custom search engines.
 */
@Composable
fun ManageSearchEnginesScreen(
    searchEngines: List<SearchEngineItem>,
    selectedEngineId: String,
    onSelectEngine: (SearchEngineItem) -> Unit,
    onAddCustomEngine: (name: String, domain: String, templateUrl: String) -> String?,
    onDeleteCustomEngine: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ChromiumSettingsBg)
            .navigationBarsPadding()
            .testTag("manage_search_engines_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChromiumSettingsTopBar(
                title = "Manage search engines",
                onBack = onBack,
                onHelpClick = null,
                backTestTag = "manage_engines_back_button"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(searchEngines, key = { _, e -> e.id }) { index, engine ->
                    val isFirst = index == 0
                    val isLast = index == searchEngines.lastIndex
                    val shape = RoundedCornerShape(
                        topStart = if (isFirst) 24.dp else 6.dp,
                        topEnd = if (isFirst) 24.dp else 6.dp,
                        bottomStart = if (isLast) 24.dp else 6.dp,
                        bottomEnd = if (isLast) 24.dp else 6.dp
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable(role = Role.Button) { onSelectEngine(engine) },
                        shape = shape,
                        color = ChromiumSettingsCardBg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SearchEngineLogo(engine = engine, size = 28.dp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = engine.name,
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    color = ChromiumSettingsInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = engine.queryUrlTemplate,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = ChromiumSettingsSubtitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (engine.isCustom) {
                                IconButton(
                                    onClick = { onDeleteCustomEngine(engine.id) },
                                    modifier = Modifier.semantics {
                                        contentDescription = "Delete ${engine.name}"
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = ChromiumSettingsSubtitle
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ChromiumRadioIndicator(selected = engine.id == selectedEngineId)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = ChromiumSettingsTeal,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_custom_engine_fab")
        ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add search engine")
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var domain by remember { mutableStateOf("") }
        var template by remember { mutableStateOf("https://example.com/search?q=%s") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = ChromiumSettingsCardBg,
            title = {
                Text(
                    text = "Add search engine",
                    fontFamily = PlusJakartaSansFamily,
                    color = ChromiumSettingsInk
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorMsg = null },
                        label = { Text("Name") },
                        placeholder = { Text("e.g. Startpage") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = domain,
                        onValueChange = { domain = it; errorMsg = null },
                        label = { Text("Keyword / Domain") },
                        placeholder = { Text("startpage.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = template,
                        onValueChange = { template = it; errorMsg = null },
                        label = { Text("URL with %s for query") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            color = Color(0xFFB3261E),
                            fontSize = 12.5.sp,
                            fontFamily = InterFontFamily
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = ChromiumSettingsTeal)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val err = onAddCustomEngine(name, domain, template)
                        if (err != null) errorMsg = err else showAddDialog = false
                    }
                ) {
                    Text("Save", color = ChromiumSettingsTeal, fontWeight = FontWeight.Medium)
                }
            }
        )
    }
}

/* ==================== Shared Exact Chromium Settings Widgets ==================== */

@Composable
internal fun ChromiumSettingsTopBar(
    title: String,
    onBack: () -> Unit,
    onHelpClick: (() -> Unit)?,
    backTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ChromiumSettingsBg)
            .statusBarsPadding()
            .height(60.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .semantics { contentDescription = "Back" }
                .testTag(backTestTag)
        ) {
            SettingsBackArrowIcon(tint = ChromiumSettingsInk)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 22.sp,
            color = ChromiumSettingsInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onHelpClick != null) {
            IconButton(
                onClick = onHelpClick,
                modifier = Modifier.semantics { contentDescription = "Help" }
            ) {
                SettingsHelpCircleIcon(tint = ChromiumSettingsInk)
            }
        }
    }
}

@Composable
internal fun ChromiumRadioIndicator(selected: Boolean) {
    val ringColor = if (selected) ChromiumSettingsTeal else UnselectedRadioInk
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = size.width * 0.105f
        drawCircle(
            color = ringColor,
            radius = (size.minDimension - stroke) / 2f,
            style = Stroke(width = stroke)
        )
        if (selected) {
            drawCircle(
                color = ChromiumSettingsTeal,
                radius = size.minDimension * 0.255f
            )
        }
    }
}

@Composable
internal fun SettingsBackArrowIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.50f),
            end = Offset(w * 0.82f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(w * 0.45f, h * 0.23f)
            lineTo(w * 0.18f, h * 0.50f)
            lineTo(w * 0.45f, h * 0.77f)
        }
        drawPath(head, color = tint, style = stroke)
    }
}

@Composable
internal fun SettingsHelpCircleIcon(tint: Color, size: Dp = 23.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = tint,
            radius = w * 0.41f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = stroke
        )
        val qPath = Path().apply {
            moveTo(w * 0.38f, h * 0.39f)
            cubicTo(w * 0.38f, h * 0.26f, w * 0.62f, h * 0.26f, w * 0.62f, h * 0.39f)
            cubicTo(w * 0.62f, h * 0.48f, w * 0.50f, h * 0.48f, w * 0.50f, h * 0.57f)
        }
        drawPath(qPath, color = tint, style = stroke)
        drawCircle(color = tint, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.69f))
    }
}

@Composable
private fun ChevronRightIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.78f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/* ==================== Exact Search Engine Brand Logos ==================== */

@Composable
private fun SearchEngineLogo(engine: SearchEngineItem, size: Dp) {
    when (engine.iconKind) {
        SearchEngineIconKind.GOOGLE -> GoogleGIcon(size = size)
        SearchEngineIconKind.DUCKDUCKGO -> DuckDuckGoBadgeIcon(size = size)
        SearchEngineIconKind.BRAVE -> BraveLionIcon(size = size)
        SearchEngineIconKind.BING -> BingMagnifierIcon(size = size)
        SearchEngineIconKind.ECOSIA -> EcosiaBadgeIcon(size = size)
        SearchEngineIconKind.CUSTOM -> {
            SubcomposeAsyncImage(
                model = BrowserStaticContent.faviconUrl(engine.domain, 128),
                contentDescription = engine.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                error = {
                    Box(
                        modifier = Modifier
                            .size(size)
                            .clip(CircleShape)
                            .background(Color(0xFFDCE3E8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = ChromiumSettingsTeal,
                            modifier = Modifier.size(size * 0.6f)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun DuckDuckGoBadgeIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Outer white ring with crisp orange circle
        drawCircle(color = Color.White, radius = w * 0.50f)
        drawCircle(
            color = DuckRingOrange,
            radius = w * 0.44f,
            style = Stroke(width = w * 0.04f)
        )
        drawCircle(color = DuckRingOrange, radius = w * 0.40f)
        // White duck head & neck silhouette
        val duck = Path().apply {
            moveTo(w * 0.34f, h * 0.85f)
            lineTo(w * 0.34f, h * 0.62f)
            cubicTo(w * 0.30f, h * 0.52f, w * 0.30f, h * 0.32f, w * 0.46f, h * 0.25f)
            cubicTo(w * 0.57f, h * 0.20f, w * 0.69f, h * 0.30f, w * 0.66f, h * 0.48f)
            lineTo(w * 0.64f, h * 0.85f)
            close()
        }
        drawPath(duck, color = Color.White)
        // Tiny hair tuft
        val tuft = Path().apply {
            moveTo(w * 0.44f, h * 0.26f)
            quadraticTo(w * 0.39f, h * 0.16f, w * 0.48f, h * 0.19f)
            quadraticTo(w * 0.47f, h * 0.14f, w * 0.53f, h * 0.24f)
            close()
        }
        drawPath(tuft, color = Color.White)
        // Yellow duck beak
        val beak = Path().apply {
            moveTo(w * 0.49f, h * 0.46f)
            quadraticTo(w * 0.68f, h * 0.44f, w * 0.72f, h * 0.53f)
            quadraticTo(w * 0.65f, h * 0.60f, w * 0.48f, h * 0.56f)
            close()
        }
        drawPath(beak, color = DuckBeakGold)
        // Eyes
        drawCircle(color = Color(0xFF1F2D4D), radius = w * 0.036f, center = Offset(w * 0.44f, h * 0.41f))
        drawCircle(color = Color(0xFF1F2D4D), radius = w * 0.036f, center = Offset(w * 0.58f, h * 0.39f))
        // Green bow tie
        val leftBow = Path().apply {
            moveTo(w * 0.50f, h * 0.74f)
            lineTo(w * 0.37f, h * 0.67f)
            lineTo(w * 0.37f, h * 0.81f)
            close()
        }
        val rightBow = Path().apply {
            moveTo(w * 0.50f, h * 0.74f)
            lineTo(w * 0.63f, h * 0.67f)
            lineTo(w * 0.63f, h * 0.81f)
            close()
        }
        drawPath(leftBow, color = DuckBowGreen)
        drawPath(rightBow, color = DuckBowGreen)
        drawCircle(color = DuckBowGreen, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.74f))
    }
}

@Composable
private fun BraveLionIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val crest = Path().apply {
            moveTo(w * 0.50f, h * 0.96f)
            lineTo(w * 0.22f, h * 0.72f)
            lineTo(w * 0.14f, h * 0.36f)
            lineTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.37f, h * 0.08f)
            lineTo(w * 0.63f, h * 0.08f)
            lineTo(w * 0.76f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.36f)
            lineTo(w * 0.78f, h * 0.72f)
            close()
        }
        drawPath(crest, color = BraveOrange)
        // White stylized lion face inside
        val face = Path().apply {
            moveTo(w * 0.50f, h * 0.82f)
            lineTo(w * 0.36f, h * 0.68f)
            lineTo(w * 0.38f, h * 0.56f)
            lineTo(w * 0.28f, h * 0.38f)
            lineTo(w * 0.38f, h * 0.29f)
            lineTo(w * 0.44f, h * 0.37f)
            lineTo(w * 0.56f, h * 0.37f)
            lineTo(w * 0.62f, h * 0.29f)
            lineTo(w * 0.72f, h * 0.38f)
            lineTo(w * 0.62f, h * 0.56f)
            lineTo(w * 0.64f, h * 0.68f)
            close()
        }
        drawPath(face, color = Color.White)
        // Orange brow/eye accents
        val leftEye = Path().apply {
            moveTo(w * 0.32f, h * 0.42f)
            lineTo(w * 0.46f, h * 0.45f)
            lineTo(w * 0.43f, h * 0.52f)
            close()
        }
        val rightEye = Path().apply {
            moveTo(w * 0.68f, h * 0.42f)
            lineTo(w * 0.54f, h * 0.45f)
            lineTo(w * 0.57f, h * 0.52f)
            close()
        }
        val nose = Path().apply {
            moveTo(w * 0.43f, h * 0.61f)
            lineTo(w * 0.57f, h * 0.61f)
            lineTo(w * 0.50f, h * 0.69f)
            close()
        }
        drawPath(leftEye, color = BraveOrange)
        drawPath(rightEye, color = BraveOrange)
        drawPath(nose, color = BraveOrange)
    }
}

@Composable
private fun BingMagnifierIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.13f
        drawCircle(
            color = BingBlue,
            radius = w * 0.27f,
            center = Offset(w * 0.40f, h * 0.40f),
            style = Stroke(width = sw)
        )
        drawLine(
            color = BingBlue,
            start = Offset(w * 0.60f, h * 0.60f),
            end = Offset(w * 0.84f, h * 0.84f),
            strokeWidth = sw * 1.15f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun EcosiaBadgeIcon(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(4.dp))
            .background(EcosiaLimeBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.86f)) {
            val w = this.size.width
            val h = this.size.height
            // Dark green Ecosia tree canopy + trunk
            drawCircle(color = EcosiaTreeDark, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.34f))
            drawCircle(color = EcosiaTreeDark, radius = w * 0.20f, center = Offset(w * 0.29f, h * 0.48f))
            drawCircle(color = EcosiaTreeDark, radius = w * 0.20f, center = Offset(w * 0.71f, h * 0.48f))
            drawCircle(color = EcosiaTreeDark, radius = w * 0.18f, center = Offset(w * 0.34f, h * 0.60f))
            drawCircle(color = EcosiaTreeDark, radius = w * 0.18f, center = Offset(w * 0.66f, h * 0.60f))
            drawRoundRect(
                color = EcosiaTreeDark,
                topLeft = Offset(w * 0.42f, h * 0.60f),
                size = Size(w * 0.16f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.04f)
            )
            // White bold 'E' inside the tree
            val barH = h * 0.085f
            val eLeft = w * 0.38f
            val eW = w * 0.25f
            drawRect(EcosiaLimeBg, Offset(eLeft, h * 0.31f), Size(barH * 0.95f, h * 0.37f))
            drawRect(EcosiaLimeBg, Offset(eLeft, h * 0.31f), Size(eW, barH))
            drawRect(EcosiaLimeBg, Offset(eLeft, h * 0.455f), Size(eW * 0.86f, barH))
            drawRect(EcosiaLimeBg, Offset(eLeft, h * 0.60f), Size(eW, barH))
        }
    }
}
