package com.gravity.browser.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.HistoryVisit
import com.gravity.browser.model.OpenTab
import com.gravity.browser.omnibox.AiModeButtonAction
import com.gravity.browser.omnibox.AiModeButtonState
import com.gravity.browser.omnibox.LocationBarActionVisibilityRequest
import com.gravity.browser.omnibox.LocationBarLayoutConstants
import com.gravity.browser.omnibox.LocationBarLayoutRules
import com.gravity.browser.omnibox.NativeAutocompleteOmniboxInput
import com.gravity.browser.omnibox.OmniboxRequestType
import com.gravity.browser.omnibox.OmniboxViewUtil
import com.gravity.browser.omnibox.QueryFulfillmentTarget
import com.gravity.browser.omnibox.UrlBar
import com.gravity.browser.omnibox.computeAiModeButtonState
import com.gravity.browser.omnibox.rememberNativeAutocompleteEditText
import com.gravity.browser.omnibox.resolveAiModeButtonAction
import com.gravity.browser.toolbar.FulfillmentMode
import com.gravity.browser.toolbar.ToolbarPhoneConstants
import com.gravity.browser.toolbar.ToolbarPhoneRules
import com.gravity.browser.toolbar.locationBarHairline
import com.gravity.browser.ui.components.AddToSearchSheetOverlay
import com.gravity.browser.ui.components.AiModeActivationChip
import com.gravity.browser.ui.components.CanvasDocIcon
import com.gravity.browser.ui.components.CreateImageIcon
import com.gravity.browser.ui.components.FillUpLeftArrowIcon
import com.gravity.browser.ui.components.GoogleGIcon
import com.gravity.browser.ui.components.SparkleSearchIcon
import androidx.compose.runtime.rememberCoroutineScope
import com.gravity.browser.omnibox.fusebox.DriveConsentDialogOverlay
import com.gravity.browser.omnibox.fusebox.FuseboxAttachmentView
import com.gravity.browser.omnibox.fusebox.FuseboxAttachmentsRow
import com.gravity.browser.omnibox.fusebox.FuseboxImageAttachmentView
import com.gravity.browser.omnibox.fusebox.FuseboxPlusButton
import com.gravity.browser.omnibox.fusebox.FuseboxRequestTypeChip
import com.gravity.browser.omnibox.styles.BrandedColorScheme
import com.gravity.browser.omnibox.styles.OmniboxResourceProvider
import com.gravity.browser.omnibox.styles.OmniboxResourceTokens
import com.gravity.browser.omnibox.styles.SemanticColorUtils
import com.gravity.browser.omnibox.suggestions.AutocompleteCandidate
import com.gravity.browser.omnibox.suggestions.AutocompleteMediator
import com.gravity.browser.omnibox.suggestions.OmniboxSuggestionsDropdown
import com.gravity.browser.omnibox.suggestions.ZeroSuggestHistoryItem
import com.gravity.browser.omnibox.suggestions.action.ReviewsActionChipIcon
import com.gravity.browser.omnibox.suggestions.base.BaseSuggestionAction
import com.gravity.browser.omnibox.suggestions.base.BaseSuggestionActionChip
import com.gravity.browser.omnibox.suggestions.base.BaseSuggestionView
import com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewBinderRules
import com.gravity.browser.omnibox.suggestions.base.DeviceFormFactor
import com.gravity.browser.omnibox.suggestions.base.RoundSides
import com.gravity.browser.omnibox.suggestions.base.SuggestionFuseboxLayoutMode
import com.gravity.browser.omnibox.suggestions.basic.BasicAutocompleteMatch
import com.gravity.browser.omnibox.suggestions.basic.BasicSuggestionProcessor
import com.gravity.browser.omnibox.suggestions.basic.SuggestionIconKind
import com.gravity.browser.omnibox.suggestions.basic.SuggestionMatchKind
import com.gravity.browser.omnibox.suggestions.entity.EntitySuggestionProcessor
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/* ==================== Chromium Material 3 Omnibox Tokens (via SemanticColorUtils) ==================== */

private val OmniScreenBg = Color(SemanticColorUtils.LIGHT_SURFACE_CONTAINER)
private val OmniBarBg = Color(SemanticColorUtils.LIGHT_SURFACE_CONTAINER_HIGH)
private val OmniCardBg = Color(SemanticColorUtils.LIGHT_SURFACE)
private val OmniChipBg = Color(SemanticColorUtils.LIGHT_SURFACE)
private val OmniInk = Color(SemanticColorUtils.LIGHT_ON_SURFACE)
private val OmniSubtleInk = Color(SemanticColorUtils.LIGHT_ON_SURFACE_VARIANT)
private val OmniHintInk = Color(SemanticColorUtils.LIGHT_ON_SURFACE_VARIANT)

private val OmniIncognitoScreenBg = Color(SemanticColorUtils.DARK_SURFACE_CONTAINER)
private val OmniIncognitoBarBg = Color(SemanticColorUtils.DARK_SURFACE_CONTAINER_HIGH)
private val OmniIncognitoCardBg = Color(SemanticColorUtils.DARK_SURFACE)
private val OmniIncognitoChipBg = Color(SemanticColorUtils.DARK_SURFACE)
private val OmniIncognitoInk = Color(SemanticColorUtils.DARK_ON_SURFACE)
private val OmniIncognitoSubtleInk = Color(SemanticColorUtils.DARK_ON_SURFACE_VARIANT)
private val OmniIncognitoHintInk = Color(SemanticColorUtils.DARK_ON_SURFACE_VARIANT)

enum class SearchComposeMode {
    DEFAULT,
    ASK_PAGE,
    AI_MODE,
    CREATE_IMAGE,
    CANVAS
}

private sealed class SearchAttachment(val id: String) {
    class GalleryImage(id: String, val uri: Uri, val label: String) : SearchAttachment(id)
    class CameraPhoto(id: String, val bitmap: Bitmap) : SearchAttachment(id)
    class DocumentFile(id: String, val uri: Uri, val name: String) : SearchAttachment(id)
    class TabContext(id: String, val title: String, val url: String, val domain: String) : SearchAttachment(id)
}

private data class OmniboxSuggestion(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val targetInput: String = title,
    val faviconDomain: String? = null,
    val thumbnailUrl: String? = null,
    val dominantColorHex: String? = null,
    val isEntity: Boolean = false,
    val isAiSparkle: Boolean = false,
    val isDirectUrl: Boolean = false,
    val isHistory: Boolean = false,
    val matchKind: SuggestionMatchKind = SuggestionMatchKind.SEARCH_SUGGEST
)

private val createImageSuggestions = listOf(
    "Create an exploded food infographic",
    "Create an origami model of the Sagrada Família",
    "Show a cross-section of layered lasagna"
)

private val canvasSuggestions = listOf(
    "Write up a quick history of the UK in 500 words with a poetic tone",
    "Help me create a web app for my pottery business",
    "Help me write a wedding speech for my best friend from university"
)

/**
 * Full-screen Chromium Omnibox overlay matching images 2, 3, 4, 5, and 6:
 * - Default mode (image 2): "+" button, "Ask Google or type URL", mic, "Related to recent searches"
 * - "+" opens "Add to your search" bottom sheet (images 3 & 4) with real Gallery, Camera, Tabs, Files
 * - Create images mode (image 5): expanded card with Google G, "Describe your image", [Create ×] chip
 * - Canvas mode (image 6): expanded card with Google G, "Create anything", [Canvas ×] chip
 * - Submits AI modes directly to free Google Chrome AI Mode (google.com/search?udm=50&q=...)
 */
@Composable
fun SearchOmniboxOverlay(
    activeTab: OpenTab?,
    openTabs: List<OpenTab>,
    history: List<HistoryVisit>,
    initialAiMode: Boolean = false,
    onDismiss: () -> Unit,
    onSubmitUrl: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isIncognito = activeTab?.isIncognito == true

    val screenBg = if (isIncognito) OmniIncognitoScreenBg else OmniScreenBg
    val barBg = if (isIncognito) OmniIncognitoBarBg else OmniBarBg
    val cardBg = if (isIncognito) OmniIncognitoCardBg else OmniCardBg
    val chipBg = if (isIncognito) OmniIncognitoChipBg else OmniChipBg
    val ink = if (isIncognito) OmniIncognitoInk else OmniInk
    val subtleInk = if (isIncognito) OmniIncognitoSubtleInk else OmniSubtleInk
    val hintInk = if (isIncognito) OmniIncognitoHintInk else OmniHintInk

    val nativeEditText = rememberNativeAutocompleteEditText(context)
    var userQuery by remember { mutableStateOf("") }
    var fullAutocompleteText by remember { mutableStateOf("") }
    var composeMode by remember(initialAiMode) {
        mutableStateOf(if (initialAiMode) SearchComposeMode.AI_MODE else SearchComposeMode.DEFAULT)
    }
    var activeSiteSearch by remember { mutableStateOf<OmniboxViewUtil.SiteSearchMatch?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var liveSuggestions by remember { mutableStateOf<List<AutocompleteCandidate>>(emptyList()) }
    var relatedSuggestions by remember { mutableStateOf<List<AutocompleteCandidate>>(emptyList()) }
    val attachments = remember { mutableStateListOf<SearchAttachment>() }
    val scope = rememberCoroutineScope()
    var isImportingAttachment by remember { mutableStateOf(false) }

    fun openAddSheet() {
        nativeEditText.clearFocus()
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        showAddSheet = true
    }

    val query = userQuery
    val isOnWebPage = activeTab != null && !activeTab.isNewTab

    // Extract the most recent search term from the active page or history for real related searches
    val recentSearchSeed = remember(activeTab?.url, history.size) {
        extractSearchQueryFromUrl(activeTab?.url)
            ?: history.firstNotNullOfOrNull { extractSearchQueryFromUrl(it.url) }
            ?: history.firstOrNull()?.title?.take(28)?.takeIf { it.isNotBlank() }
    }

    // Zero-permission Android Photo Picker (Gallery)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingAttachment = true
                try {
                    val label = withContext(Dispatchers.IO) { resolveDisplayName(context, uri) } ?: "Photo"
                    attachments.add(SearchAttachment.GalleryImage(UUID.randomUUID().toString(), uri, label))
                    onShowMessage("Attached $label")
                } finally {
                    isImportingAttachment = false
                }
            }
        }
    }

    // System Camera Intent (no broad camera permission required)
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            attachments.add(SearchAttachment.CameraPhoto(UUID.randomUUID().toString(), bitmap))
            onShowMessage("Photo captured")
        }
    }

    // Zero-permission SAF Document Picker (Files)
    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingAttachment = true
                try {
                    val name = withContext(Dispatchers.IO) { resolveDisplayName(context, uri) } ?: "Document"
                    attachments.add(SearchAttachment.DocumentFile(UUID.randomUUID().toString(), uri, name))
                    onShowMessage("Attached $name")
                } finally {
                    isImportingAttachment = false
                }
            }
        }
    }

    // Real Android Voice Search
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                nativeEditText.replaceAllTextFromAutocomplete(spoken)
                userQuery = spoken
                fullAutocompleteText = spoken
            }
        }
    }

    fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search")
        }
        runCatching {
            voiceLauncher.launch(intent)
        }.onFailure {
            onShowMessage("Voice search is unavailable on this device")
        }
    }

    fun submitQuery(rawPrompt: String, forceAiMode: Boolean = false) {
        val clean = OmniboxViewUtil.sanitizeTextForPaste(rawPrompt)
        if (clean.isEmpty()) return

        // Handle active Chromium site-search chip (@youtube, @wikipedia, etc.)
        val siteSearch = activeSiteSearch
        if (siteSearch != null && !forceAiMode && composeMode == SearchComposeMode.DEFAULT) {
            val destination = siteSearch.queryUrlTemplate.replace("%s", Uri.encode(clean))
            onSubmitUrl(destination)
            return
        }

        val attachmentNote = if (attachments.isNotEmpty()) {
            val labels = attachments.map { att ->
                when (att) {
                    is SearchAttachment.GalleryImage -> att.label
                    is SearchAttachment.CameraPhoto -> "camera photo"
                    is SearchAttachment.DocumentFile -> att.name
                    is SearchAttachment.TabContext -> att.domain.ifBlank { att.title }
                }
            }
            " (with ${labels.joinToString(", ")})"
        } else ""

        val effectiveMode = if (forceAiMode && composeMode == SearchComposeMode.DEFAULT) {
            SearchComposeMode.AI_MODE
        } else {
            composeMode
        }

        val destination = when (effectiveMode) {
            SearchComposeMode.DEFAULT -> clean
            SearchComposeMode.AI_MODE ->
                "https://www.google.com/search?udm=50&q=${Uri.encode(clean + attachmentNote)}"
            SearchComposeMode.ASK_PAGE -> {
                val pageRef = activeTab?.title?.takeIf { !activeTab.isNewTab && it.isNotBlank() }
                    ?: activeTab?.domain?.takeIf { it.isNotBlank() }
                    ?: "this page"
                "https://www.google.com/search?udm=50&q=${Uri.encode("About $pageRef: $clean$attachmentNote")}"
            }
            SearchComposeMode.CREATE_IMAGE ->
                "https://www.google.com/search?udm=50&q=${Uri.encode("Create image: $clean$attachmentNote")}"
            SearchComposeMode.CANVAS ->
                "https://www.google.com/search?udm=50&q=${Uri.encode("Canvas: $clean$attachmentNote")}"
        }
        onSubmitUrl(destination)
    }

    // Fetch live Google autocomplete suggestions when user types
    LaunchedEffect(query, composeMode, activeSiteSearch) {
        val trimmed = query.trim()
        if (composeMode == SearchComposeMode.DEFAULT && activeSiteSearch == null && trimmed.isNotEmpty()) {
            delay(140L)
            liveSuggestions = fetchGoogleSuggestions(trimmed)
        } else {
            liveSuggestions = emptyList()
        }
    }

    // Fetch live related searches when on a web page based on active page search/history
    LaunchedEffect(recentSearchSeed, isOnWebPage) {
        val seed = recentSearchSeed?.trim()
        if (isOnWebPage && !seed.isNullOrBlank()) {
            relatedSuggestions = fetchGoogleSuggestions(seed)
        } else {
            relatedSuggestions = emptyList()
        }
    }

    // Compute inline autocomplete candidate for Chromium's AutocompleteEditText
    val inlineAutocompletePair: Pair<String?, String?> = remember(
        userQuery,
        composeMode,
        activeSiteSearch,
        liveSuggestions,
        history.size
    ) {
        if (composeMode != SearchComposeMode.DEFAULT || activeSiteSearch != null || userQuery.isBlank()) {
            null to null
        } else {
            val trimmed = userQuery
            // Check history domain/URL match first (like Chromium's HistoryURLProvider)
            val historyDomainMatch = history.firstNotNullOfOrNull { visit ->
                val domain = visit.domain.removePrefix("www.")
                val suffix = OmniboxViewUtil.computeInlineAutocomplete(trimmed, domain)
                if (suffix != null) suffix to visit.title.takeIf { it.isNotBlank() } else null
            }
            if (historyDomainMatch != null) {
                historyDomainMatch
            } else {
                val queryMatch = liveSuggestions.firstNotNullOfOrNull { suggestion ->
                    OmniboxViewUtil.computeInlineAutocomplete(trimmed, suggestion.title)
                }
                queryMatch to null
            }
        }
    }

    // Pure derived Chromium AiModeButtonState (never stored as a source of truth!)
    val isUrlInput = remember(query, composeMode) {
        composeMode == SearchComposeMode.DEFAULT && OmniboxViewUtil.looksLikeDirectUrl(query)
    }
    val requestType = when (composeMode) {
        SearchComposeMode.DEFAULT -> OmniboxRequestType.SEARCH
        SearchComposeMode.AI_MODE -> OmniboxRequestType.AI_MODE
        SearchComposeMode.ASK_PAGE -> OmniboxRequestType.ASK_PAGE
        SearchComposeMode.CREATE_IMAGE -> OmniboxRequestType.IMAGE_GENERATION
        SearchComposeMode.CANVAS -> OmniboxRequestType.CANVAS
    }
    val fulfillmentTarget = when {
        composeMode != SearchComposeMode.DEFAULT -> QueryFulfillmentTarget.AI_MODE
        activeSiteSearch != null -> QueryFulfillmentTarget.DISABLED
        isUrlInput -> QueryFulfillmentTarget.DIRECT_URL
        else -> QueryFulfillmentTarget.SRP
    }
    val aiModeButtonState = computeAiModeButtonState(
        fulfillmentTarget = fulfillmentTarget,
        requestType = requestType,
        hasText = query.isNotBlank(),
        hasAttachments = attachments.isNotEmpty(),
        isAiModeEnabled = true,
        hasSiteSearchChip = activeSiteSearch != null
    )

    fun handleAiModeChipClick() {
        when (resolveAiModeButtonAction(aiModeButtonState)) {
            AiModeButtonAction.EnterAiMode -> composeMode = SearchComposeMode.AI_MODE
            AiModeButtonAction.ExitAiMode -> composeMode = SearchComposeMode.DEFAULT
            AiModeButtonAction.SubmitAiMode -> {
                val target = fullAutocompleteText.ifBlank { query }
                submitQuery(target, forceAiMode = true)
            }
            AiModeButtonAction.EnterAiModeAndSubmit -> {
                val target = fullAutocompleteText.ifBlank { query }
                submitQuery(target, forceAiMode = true)
            }
            AiModeButtonAction.None -> Unit
        }
    }

    fun handleUserTextUpdate(newUserText: String, newFullText: String, hasAutocomplete: Boolean) {
        val trigger = if (composeMode == SearchComposeMode.DEFAULT && activeSiteSearch == null) {
            OmniboxViewUtil.detectSiteSearchTrigger(newUserText)
        } else {
            null
        }
        if (trigger != null) {
            activeSiteSearch = trigger
            nativeEditText.replaceAllTextFromAutocomplete("")
            userQuery = ""
            fullAutocompleteText = ""
            return
        }
        userQuery = newUserText
        fullAutocompleteText = if (hasAutocomplete) newFullText else newUserText
    }

    BackHandler {
        when {
            showAddSheet -> showAddSheet = false
            activeSiteSearch != null -> activeSiteSearch = null
            composeMode != SearchComposeMode.DEFAULT -> composeMode = SearchComposeMode.DEFAULT
            else -> onDismiss()
        }
    }

    val isExpandedCardMode = composeMode != SearchComposeMode.DEFAULT || attachments.isNotEmpty()

    // ToolbarPhone URL focus expansion animation (225ms FastOutSlowIn)
    var focusAnimStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        focusAnimStarted = true
    }
    val urlFocusFraction by animateFloatAsState(
        targetValue = if (focusAnimStarted) 1f else 0f,
        animationSpec = tween(
            durationMillis = ToolbarPhoneConstants.URL_FOCUS_CHANGE_ANIMATION_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "omnibox_url_focus_fraction"
    )
    val locationBarCornerRadius = if (!isExpandedCardMode) {
        28.dp
    } else {
        ToolbarPhoneRules.computeLocationBarCornerRadiusDp(
            isLocationBarShownInNtp = !isOnWebPage,
            urlFocusChangeFraction = urlFocusFraction
        ).dp
    }
    val fulfillmentMode = if (composeMode != SearchComposeMode.DEFAULT) {
        FulfillmentMode.AIM
    } else {
        FulfillmentMode.DEFAULT
    }
    val hairlineBehavior = ToolbarPhoneRules.computeHairlineBehavior(
        urlHasFocus = true,
        fulfillmentMode = fulfillmentMode
    )

    // ToolbarPhone.onSuggestionDropdownScroll / onSuggestionDropdownOverscrolledToTop
    val suggestionsListState = rememberLazyListState()
    val isDropdownScrolled by remember {
        derivedStateOf {
            suggestionsListState.firstVisibleItemIndex > 0 ||
                suggestionsListState.firstVisibleItemScrollOffset > 0
        }
    }
    val resourceProvider = remember(isIncognito) {
        OmniboxResourceProvider(
            initialColorScheme = if (isIncognito) {
                BrandedColorScheme.INCOGNITO
            } else {
                BrandedColorScheme.APP_DEFAULT
            }
        )
    }
    val suggestionColorScheme = remember(resourceProvider) {
        resourceProvider.toBaseSuggestionColorScheme(SuggestionFuseboxLayoutMode.COMPACT)
    }
    val headerBg by animateColorAsState(
        targetValue = if (isDropdownScrolled) {
            Color(resourceProvider.getScrolledOmniboxBackgroundColor())
        } else {
            screenBg
        },
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "omnibox_header_bg"
    )
    val scrollHairlineAlpha by animateFloatAsState(
        targetValue = if (isDropdownScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "omnibox_scroll_hairline_alpha"
    )
    val scrollHairlineColor = Color(resourceProvider.getPopupDividerLineColor())

    val displayedSuggestions: List<OmniboxSuggestion> = remember(
        composeMode,
        query,
        liveSuggestions,
        relatedSuggestions,
        history.size
    ) {
        when (composeMode) {
            SearchComposeMode.CREATE_IMAGE -> {
                val base = if (query.isBlank()) createImageSuggestions
                else createImageSuggestions.filter { it.contains(query, ignoreCase = true) }
                    .ifEmpty { listOf(query.trim()) }
                base.mapIndexed { idx, s ->
                    OmniboxSuggestion(
                        id = "img_$idx",
                        title = s,
                        isAiSparkle = true,
                        matchKind = SuggestionMatchKind.AI_SUGGEST
                    )
                }
            }
            SearchComposeMode.CANVAS -> {
                val base = if (query.isBlank()) canvasSuggestions
                else canvasSuggestions.filter { it.contains(query, ignoreCase = true) }
                    .ifEmpty { listOf(query.trim()) }
                base.mapIndexed { idx, s ->
                    OmniboxSuggestion(
                        id = "cnv_$idx",
                        title = s,
                        isAiSparkle = true,
                        matchKind = SuggestionMatchKind.AI_SUGGEST
                    )
                }
            }
            SearchComposeMode.AI_MODE, SearchComposeMode.ASK_PAGE -> {
                val prompts = if (composeMode == SearchComposeMode.ASK_PAGE) {
                    listOf(
                        "Summarise the key points on this page",
                        "Explain this page in simple terms",
                        "What are the main takeaways?"
                    )
                } else {
                    listOf(
                        "Compare the latest smartphones under 30k",
                        "Plan a 3-day weekend trip itinerary",
                        "Explain quantum computing simply"
                    )
                }
                val source = if (query.isBlank()) prompts else listOf(query.trim()) + prompts.take(2)
                source.mapIndexed { idx, s ->
                    OmniboxSuggestion(
                        id = "ai_$idx",
                        title = s,
                        isAiSparkle = true,
                        matchKind = SuggestionMatchKind.AI_SUGGEST
                    )
                }
            }
            SearchComposeMode.DEFAULT -> {
                if (query.isNotBlank()) {
                    val trimmed = query.trim()
                    val looksLikeUrl = !trimmed.contains(" ") && trimmed.contains(".")
                    val historyTerms = history.mapNotNull { visit ->
                        (extractSearchQueryFromUrl(visit.url) ?: visit.title.takeIf { it.isNotBlank() })
                            ?.trim()
                            ?.lowercase()
                    }.toSet()
                    AutocompleteMediator.onTextChanged(
                        rawQuery = trimmed,
                        liveCandidates = liveSuggestions,
                        historyTermsLower = historyTerms,
                        looksLikeUrl = looksLikeUrl
                    ).mapIndexed { idx, candidate ->
                        OmniboxSuggestion(
                            id = if (idx == 0) "direct" else "live_$idx",
                            title = candidate.title,
                            subtitle = candidate.subtitle,
                            targetInput = candidate.targetInput,
                            faviconDomain = candidate.faviconDomain,
                            thumbnailUrl = candidate.thumbnailUrl,
                            dominantColorHex = candidate.dominantColorHex,
                            isEntity = candidate.isEntity,
                            isDirectUrl = candidate.isDirectUrl,
                            isHistory = candidate.isHistory,
                            matchKind = candidate.matchKind
                        )
                    }
                } else if (!isOnWebPage) {
                    // Image 1 Zero-Suggest state via AutocompleteMediator.startZeroSuggest()
                    val historyEntries = history.mapNotNull { visit ->
                        val searchLabel = extractSearchQueryFromUrl(visit.url)
                        val label = searchLabel
                            ?: visit.title.takeIf { it.isNotBlank() }
                            ?: visit.domain
                        if (label.isBlank()) null
                        else ZeroSuggestHistoryItem(
                            label = label,
                            targetInput = if (searchLabel != null) label else visit.url
                        )
                    }
                    AutocompleteMediator.startZeroSuggest(historyEntries).mapIndexed { idx, candidate ->
                        OmniboxSuggestion(
                            id = if (candidate.isHistory) "nhist_$idx" else "starter_$idx",
                            title = candidate.title,
                            subtitle = candidate.subtitle,
                            targetInput = candidate.targetInput,
                            faviconDomain = candidate.faviconDomain,
                            thumbnailUrl = candidate.thumbnailUrl,
                            dominantColorHex = candidate.dominantColorHex,
                            isEntity = candidate.isEntity,
                            isHistory = candidate.isHistory,
                            matchKind = candidate.matchKind
                        )
                    }
                } else {
                    val items = mutableListOf<OmniboxSuggestion>()
                    relatedSuggestions.take(6).forEachIndexed { idx, candidate ->
                        items.add(
                            OmniboxSuggestion(
                                id = "rel_$idx",
                                title = candidate.title,
                                subtitle = candidate.subtitle,
                                targetInput = candidate.targetInput,
                                thumbnailUrl = candidate.thumbnailUrl,
                                dominantColorHex = candidate.dominantColorHex,
                                isEntity = candidate.isEntity,
                                matchKind = candidate.matchKind
                            )
                        )
                    }
                    if (items.size < 6) {
                        history
                            .distinctBy { it.title }
                            .take(6 - items.size)
                            .forEachIndexed { idx, visit ->
                                items.add(
                                    OmniboxSuggestion(
                                        id = "hist_$idx",
                                        title = visit.title.ifBlank { visit.domain },
                                        subtitle = visit.domain.takeIf { it.isNotBlank() },
                                        targetInput = visit.url,
                                        faviconDomain = visit.domain.takeIf { it.isNotBlank() },
                                        isEntity = true,
                                        matchKind = SuggestionMatchKind.ENTITY
                                    )
                                )
                            }
                    }
                    items
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .testTag("home_search_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .then(if (!showAddSheet) Modifier.imePadding() else Modifier)
        ) {
            val inlineSuffix = inlineAutocompletePair.first
            val additionalLabel = inlineAutocompletePair.second

            // Header container reacts to suggestion list scroll (ToolbarPhone.onSuggestionDropdownScroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .statusBarsPadding()
            ) {
            // Top Omnibox Bar — single pill OR expanded multi-line card using the SAME native AutocompleteEditText
            if (!isExpandedCardMode) {
                Surface(
                    color = Color(resourceProvider.getSearchBarBackgroundColor(isFocused = true)),
                    shape = RoundedCornerShape(locationBarCornerRadius),
                    shadowElevation = if (isIncognito) 0.dp else 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = OmniboxResourceTokens.SideSpacingSmallest,
                            end = OmniboxResourceTokens.SideSpacingSmallest,
                            top = OmniboxResourceTokens.LocationBarVerticalMargin,
                            bottom = 5.dp
                        )
                        .height(OmniboxResourceTokens.LocationBarHeight)
                        .locationBarHairline(
                            hairlineBehavior = hairlineBehavior,
                            cornerRadius = locationBarCornerRadius,
                            standbyColor = scrollHairlineColor
                        )
                ) {
                    val density = LocalDensity.current
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val barWidthPx = with(density) { maxWidth.roundToPx() }
                        val thresholdPx = with(density) { LocationBarLayoutConstants.MinimalisticUiThreshold.roundToPx() }
                        val minExpandedPx = with(density) { LocationBarLayoutConstants.MinWidthForExpandedActivationChip.roundToPx() }
                        val chipCompactDeltaPx = with(density) { 54.dp.roundToPx() }
                        val urlActionEndMargin = 4.dp
                        var urlFieldWidthPx by remember { mutableStateOf(0) }
                        val resolvedActions = LocationBarLayoutRules.resolveActionVisibility(
                            request = LocationBarActionVisibilityRequest(
                                showUrlButtons = true,
                                showDeleteButton = query.isNotEmpty(),
                                showMicButton = query.isEmpty(),
                                aiModeButtonState = AiModeButtonState.HIDDEN
                            ),
                            locationBarWidthPx = barWidthPx,
                            minimalisticUiThresholdPx = thresholdPx
                        )
                        val measuredQueryPx = remember(query, nativeEditText) {
                            if (query.isEmpty()) {
                                0
                            } else if (nativeEditText is UrlBar) {
                                nativeEditText.getTextWidth()
                            } else {
                                nativeEditText.paint.measureText(query).toInt()
                            }
                        }
                        val effectiveUrlWidthPx = urlFieldWidthPx.takeIf { it > 0 }
                            ?: (barWidthPx - with(density) { 120.dp.roundToPx() }).coerceAtLeast(1)
                        val isChipCompact = LocationBarLayoutRules.shouldCompactActivationChip(
                            locationBarWidthPx = barWidthPx,
                            minWidthForExpandedPx = minExpandedPx,
                            urlBarWidthPx = effectiveUrlWidthPx,
                            urlBarTextWidthPx = measuredQueryPx,
                            chipCompactWidthDeltaPx = chipCompactDeltaPx,
                            currentlyCompact = false
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 4.dp, end = urlActionEndMargin),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = ::openAddSheet,
                                modifier = Modifier
                                    .testTag("omnibox_add_button")
                                    .semantics { contentDescription = "Add to your search" }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = subtleInk,
                                    modifier = Modifier.size(23.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .onSizeChanged { urlFieldWidthPx = it.width },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                NativeAutocompleteOmniboxInput(
                                    editText = nativeEditText,
                                    placeholder = if (activeSiteSearch != null) {
                                        "Search ${activeSiteSearch?.displayLabel}"
                                    } else {
                                        "Ask Google or type URL"
                                    },
                                    isExpandedMultiline = false,
                                    isIncognito = isIncognito,
                                    siteSearchLabel = activeSiteSearch?.displayLabel,
                                    inlineAutocompleteSuffix = inlineSuffix,
                                    additionalText = additionalLabel,
                                    shouldRequestFocus = !showAddSheet,
                                    userTextForAutocomplete = userQuery,
                                    onUserTextChanged = ::handleUserTextUpdate,
                                    onSubmit = { submitQuery(it) },
                                    onSiteSearchCleared = { activeSiteSearch = null },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (resolvedActions.deleteVisible) {
                                IconButton(
                                    onClick = {
                                        nativeEditText.replaceAllTextFromAutocomplete("")
                                        userQuery = ""
                                        fullAutocompleteText = ""
                                    },
                                    modifier = Modifier.semantics { contentDescription = "Clear search" }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = subtleInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Native Chromium derived AiModeButtonState chip with LocationBarLayout compact gating
                            if (resolvedActions.activationChipVisible) {
                                AiModeActivationChip(
                                    state = aiModeButtonState,
                                    isIncognito = isIncognito,
                                    isCompact = isChipCompact,
                                    onClick = ::handleAiModeChipClick,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                            }

                            if (resolvedActions.micVisible) {
                                IconButton(
                                    onClick = ::launchVoiceInput,
                                    modifier = Modifier
                                        .testTag("omnibox_mic_button")
                                        .semantics { contentDescription = "Voice search" }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = null,
                                        tint = subtleInk,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (!additionalLabel.isNullOrBlank() && query.isNotBlank()) {
                    Text(
                        text = additionalLabel,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = hintInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 28.dp, bottom = 4.dp)
                    )
                }
            } else {
                // Expanded omnibox card (Create images / Canvas / AI Mode / Ask page / attachments)
                val placeholderText = when (composeMode) {
                    SearchComposeMode.CREATE_IMAGE -> "Describe your image"
                    SearchComposeMode.CANVAS -> "Create anything"
                    SearchComposeMode.ASK_PAGE -> "Ask about this page"
                    SearchComposeMode.AI_MODE -> "Ask AI Mode anything"
                    SearchComposeMode.DEFAULT -> "Ask Google or type URL"
                }

                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(locationBarCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = OmniboxResourceTokens.SideSpacingSmallest,
                            vertical = OmniboxResourceTokens.LocationBarVerticalMargin
                        )
                        .locationBarHairline(
                            hairlineBehavior = hairlineBehavior,
                            cornerRadius = locationBarCornerRadius,
                            standbyColor = scrollHairlineColor
                        )
                        .testTag("omnibox_expanded_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 6.dp)
                    ) {
                        // Row 1: Google G icon + native AutocompleteEditText
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoogleGIcon(size = 22.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 28.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                NativeAutocompleteOmniboxInput(
                                    editText = nativeEditText,
                                    placeholder = placeholderText,
                                    isExpandedMultiline = true,
                                    isIncognito = isIncognito,
                                    siteSearchLabel = activeSiteSearch?.displayLabel,
                                    inlineAutocompleteSuffix = null,
                                    additionalText = null,
                                    shouldRequestFocus = !showAddSheet,
                                    userTextForAutocomplete = userQuery,
                                    onUserTextChanged = ::handleUserTextUpdate,
                                    onSubmit = { submitQuery(it) },
                                    onSiteSearchCleared = { activeSiteSearch = null },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // @+id/location_bar_attachments (with 8.dp horizontal fading edges)
                        FuseboxAttachmentsRow(visible = attachments.isNotEmpty()) {
                            attachments.forEach { att ->
                                    when (att) {
                                        is SearchAttachment.GalleryImage -> FuseboxImageAttachmentView(
                                            backgroundColor = chipBg,
                                            removeIconTint = if (isIncognito) Color(0xFFE8EAED) else Color(0xFF444746),
                                            removeBackdropColor = if (isIncognito) Color(0xB3202124) else Color(0xB3FFFFFF),
                                            onRemove = { attachments.remove(att) }
                                        ) {
                                            AsyncImage(
                                                model = att.uri,
                                                contentDescription = att.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        is SearchAttachment.CameraPhoto -> FuseboxImageAttachmentView(
                                            backgroundColor = chipBg,
                                            removeIconTint = if (isIncognito) Color(0xFFE8EAED) else Color(0xFF444746),
                                            removeBackdropColor = if (isIncognito) Color(0xB3202124) else Color(0xB3FFFFFF),
                                            onRemove = { attachments.remove(att) }
                                        ) {
                                            Image(
                                                bitmap = att.bitmap.asImageBitmap(),
                                                contentDescription = "Camera photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        is SearchAttachment.DocumentFile -> FuseboxAttachmentView(
                                            title = att.name,
                                            backgroundColor = chipBg,
                                            primaryInk = ink,
                                            subtleInk = subtleInk,
                                            onRemove = { attachments.remove(att) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = ink,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        is SearchAttachment.TabContext -> FuseboxAttachmentView(
                                            title = att.domain.ifBlank { att.title },
                                            backgroundColor = chipBg,
                                            primaryInk = ink,
                                            subtleInk = subtleInk,
                                            onRemove = { attachments.remove(att) }
                                        ) {
                                            if (att.domain.isNotBlank()) {
                                                AsyncImage(
                                                    model = BrowserStaticContent.faviconUrl(att.domain, 48),
                                                    contentDescription = att.domain,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Public,
                                                    contentDescription = null,
                                                    tint = ink,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Row 2: [+]  [Mode Chip ×]  ...  [Mic / Derived AiModeButtonState Chip]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FuseboxPlusButton(
                                iconTint = ink,
                                onClick = ::openAddSheet,
                                testTag = "omnibox_add_button"
                            )

                            if (composeMode != SearchComposeMode.DEFAULT && composeMode != SearchComposeMode.AI_MODE) {
                                val modeLabel = when (composeMode) {
                                    SearchComposeMode.CREATE_IMAGE -> "Create"
                                    SearchComposeMode.CANVAS -> "Canvas"
                                    SearchComposeMode.ASK_PAGE -> "This page"
                                    else -> ""
                                }
                                FuseboxRequestTypeChip(
                                    label = modeLabel,
                                    chipBackgroundColor = chipBg,
                                    contentColor = ink,
                                    onClear = { composeMode = SearchComposeMode.DEFAULT },
                                    startIcon = {
                                        when (composeMode) {
                                            SearchComposeMode.CREATE_IMAGE -> CreateImageIcon(tint = ink, size = 18.dp)
                                            SearchComposeMode.CANVAS -> CanvasDocIcon(tint = ink, size = 18.dp)
                                            SearchComposeMode.ASK_PAGE -> GoogleGIcon(size = 16.dp)
                                            else -> {}
                                        }
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            if (query.isEmpty()) {
                                IconButton(
                                    onClick = ::launchVoiceInput,
                                    modifier = Modifier
                                        .testTag("omnibox_mic_button")
                                        .semantics { contentDescription = "Voice input" }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = null,
                                        tint = ink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Derived AiModeButtonState button handles VISIBLE_ACTIVE, VISIBLE_ACTIVE_SEND, VISIBLE_INACTIVE_SEND
                            AiModeActivationChip(
                                state = aiModeButtonState,
                                isIncognito = isIncognito,
                                onClick = ::handleAiModeChipClick,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }
                }
            }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = scrollHairlineColor.copy(alpha = scrollHairlineAlpha),
                    modifier = Modifier.testTag("omnibox_scroll_hairline")
                )
            } // End header container

            val sectionHeaderTitle = if (
                composeMode == SearchComposeMode.DEFAULT && query.isEmpty() && isOnWebPage
            ) {
                "Related to recent searches"
            } else {
                null
            }

            // Real Chromium OmniboxSuggestionsDropdown with OmniboxResourceProvider spacing/colors,
            // scroll-to-hide keyboard, keyboard traversal, and 1500ms debounced TalkBack announcement.
            OmniboxSuggestionsDropdown(
                items = displayedSuggestions,
                key = { _, item -> item.id },
                resourceProvider = resourceProvider,
                listState = suggestionsListState,
                headerTitle = sectionHeaderTitle,
                headerColor = subtleInk,
                onKeyboardVisibilityChange = { show ->
                    if (show) keyboardController?.show() else keyboardController?.hide()
                },
                onActivateItem = { _, item -> submitQuery(item.targetInput) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { idx, item, isKeyboardSelected ->
                val positionalMode = BaseSuggestionViewBinderRules.computePositionalMode(
                    index = idx,
                    totalCount = displayedSuggestions.size
                )
                val rounding = BaseSuggestionViewBinderRules.computeRoundingEdges(
                    positionalMode = positionalMode,
                    roundSides = RoundSides.TOP_AND_BOTTOM
                )
                val cardShape = RoundedCornerShape(
                    topStart = if (rounding.roundTopEdge) OmniboxResourceTokens.SuggestionOuterCornerRadius else OmniboxResourceTokens.SuggestionInnerCornerRadius,
                    topEnd = if (rounding.roundTopEdge) OmniboxResourceTokens.SuggestionOuterCornerRadius else OmniboxResourceTokens.SuggestionInnerCornerRadius,
                    bottomStart = if (rounding.roundBottomEdge) OmniboxResourceTokens.SuggestionOuterCornerRadius else OmniboxResourceTokens.SuggestionInnerCornerRadius,
                    bottomEnd = if (rounding.roundBottomEdge) OmniboxResourceTokens.SuggestionOuterCornerRadius else OmniboxResourceTokens.SuggestionInnerCornerRadius
                )
                val isEntitySuggestion = EntitySuggestionProcessor.doesProcessSuggestion(item.matchKind) ||
                    item.faviconDomain != null
                val processedEntity = remember(
                    item.id,
                    item.title,
                    item.subtitle,
                    item.thumbnailUrl,
                    item.dominantColorHex,
                    isEntitySuggestion,
                    query,
                    idx,
                    displayedSuggestions.size,
                    sectionHeaderTitle
                ) {
                    if (isEntitySuggestion) {
                        EntitySuggestionProcessor.populateModel(
                            match = BasicAutocompleteMatch(
                                displayText = item.title,
                                description = item.subtitle,
                                url = if (item.isDirectUrl || item.targetInput.startsWith("http")) item.targetInput else "",
                                matchKind = SuggestionMatchKind.ENTITY,
                                hasEntityImage = true
                            ),
                            typedQuery = query,
                            thumbnailUrl = item.thumbnailUrl,
                            dominantColorHex = item.dominantColorHex,
                            indexInGroup0Based = idx,
                            totalInGroup = displayedSuggestions.size,
                            headerTitle = sectionHeaderTitle
                        )
                    } else {
                        null
                    }
                }
                val processed = remember(
                    item.id,
                    item.title,
                    item.subtitle,
                    item.targetInput,
                    item.matchKind,
                    processedEntity,
                    query,
                    idx,
                    displayedSuggestions.size,
                    sectionHeaderTitle,
                    resourceProvider.isDesktopPlatform
                ) {
                    processedEntity?.model ?: BasicSuggestionProcessor.populateModel(
                        match = BasicAutocompleteMatch(
                            displayText = item.title,
                            description = item.subtitle,
                            url = if (item.isDirectUrl || item.targetInput.startsWith("http")) item.targetInput else "",
                            matchKind = item.matchKind,
                            hasEntityImage = false,
                            wrapPrimaryText = true
                        ),
                        typedQuery = query,
                        isDesktopPlatform = resourceProvider.isDesktopPlatform,
                        indexInGroup0Based = idx,
                        totalInGroup = displayedSuggestions.size,
                        headerTitle = sectionHeaderTitle
                    )
                }
                val actionChips = remember(item.id, item.title, processed.offerReviewsChip, subtleInk) {
                    if (processed.offerReviewsChip) {
                        listOf(
                            BaseSuggestionActionChip(
                                id = "reviews_${item.id}",
                                label = "Reviews",
                                onClick = { submitQuery("${item.title} reviews") },
                                leadingIcon = { ReviewsActionChipIcon(tint = subtleInk) }
                            )
                        )
                    } else {
                        emptyList()
                    }
                }
                val line2Color = Color(
                    resourceProvider.colorTypeToSuggestionTextColor(processed.textLine2ColorType)
                )
                val useLargeIcon = processedEntity != null
                val entityBgColor = if (useLargeIcon) {
                    processedEntity?.dominantColorArgb?.let { Color(it) }
                        ?: if (isIncognito) Color(0xFF3A3E45) else Color.White
                } else {
                    Color.Transparent
                }

                BaseSuggestionView(
                    positionalMode = positionalMode,
                    roundSides = RoundSides.TOP_AND_BOTTOM,
                    layoutMode = SuggestionFuseboxLayoutMode.COMPACT,
                    formFactor = DeviceFormFactor.PHONE,
                    colorScheme = suggestionColorScheme,
                    showDecorationIcon = true,
                    useLargeDecorationIcon = useLargeIcon,
                    useRoundedDecorationCorners = useLargeIcon,
                    decorationBackgroundColor = entityBgColor,
                    actionButtons = if (processed.showRefineButton) {
                        listOf(
                            BaseSuggestionAction(
                                id = "refine_${item.id}",
                                accessibilityDescription = "Use suggestion",
                                showOnlyOnFocus = false,
                                allowTint = true,
                                onClick = {
                                    nativeEditText.replaceAllTextFromAutocomplete(item.title)
                                    userQuery = item.title
                                    fullAutocompleteText = item.title
                                },
                                icon = { FillUpLeftArrowIcon(tint = subtleInk, size = 20.dp) }
                            )
                        )
                    } else {
                        emptyList()
                    },
                    actionChips = actionChips,
                    onActivate = { _ -> submitQuery(item.targetInput) },
                    onLongClick = {
                        nativeEditText.replaceAllTextFromAutocomplete(item.title)
                        userQuery = item.title
                        fullAutocompleteText = item.title
                        onShowMessage("Suggestion added to search bar")
                    },
                    modifier = Modifier
                        .semantics { contentDescription = processed.contentDescriptionSupplier() }
                        .then(
                            if (isKeyboardSelected) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    color = suggestionColorScheme.focusRingColor,
                                    shape = cardShape
                                )
                            } else {
                                Modifier
                            }
                        ),
                    testTag = "omnibox_suggestion_$idx",
                    decorationIcon = {
                        when (processed.iconKind) {
                            SuggestionIconKind.ENTITY_FAVICON -> when {
                                processedEntity?.thumbnailUrl != null -> AsyncImage(
                                    model = processedEntity.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                item.faviconDomain != null -> AsyncImage(
                                    model = BrowserStaticContent.faviconUrl(item.faviconDomain, 96),
                                    contentDescription = item.title,
                                    modifier = Modifier.size(24.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = subtleInk,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            SuggestionIconKind.SPARKLE -> SparkleSearchIcon(tint = subtleInk, size = 23.dp)
                            SuggestionIconKind.HISTORY -> Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.TRENDING -> Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.VOICE_MIC -> Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.STAR_BOOKMARK -> Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.SUB_ARROW_RIGHT -> Icon(
                                imageVector = Icons.Rounded.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.LIGHTBULB -> Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.ATTACH_FILE -> Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.TAB -> Icon(
                                imageVector = Icons.Rounded.Tab,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.DOCUMENT_PDF -> Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = Color(0xFFD93025),
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.DOCUMENT_FOLDER -> Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.DOCUMENT_DOCS,
                            SuggestionIconKind.DOCUMENT_FORMS,
                            SuggestionIconKind.DOCUMENT_SHEETS,
                            SuggestionIconKind.DOCUMENT_SLIDES,
                            SuggestionIconKind.DOCUMENT_IMAGE,
                            SuggestionIconKind.DOCUMENT_VIDEO,
                            SuggestionIconKind.DOCUMENT_DRIVE -> Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = if (processed.iconAllowTint) subtleInk else Color(0xFF1A73E8),
                                modifier = Modifier.size(22.dp)
                            )
                            SuggestionIconKind.GLOBE -> Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(21.dp)
                            )
                            SuggestionIconKind.SEARCH -> Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = subtleInk,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    contentView = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = processed.textLine1,
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                lineHeight = 21.sp,
                                color = ink,
                                maxLines = if (processed.wrapLine1) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!processed.textLine2.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = processed.textLine2,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.5.sp,
                                    color = line2Color,
                                    maxLines = if (processed.wrapLine2) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                )
            }
        }

        // Exact "+" bottom sheet ("Add to your search", images 3/4 & b0266513/32fbd7ca)
        AddToSearchSheetOverlay(
            visible = showAddSheet,
            showAskAboutPage = isOnWebPage,
            openTabs = openTabs,
            onDismiss = { showAddSheet = false },
            onGalleryClick = {
                showAddSheet = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onCameraClick = {
                showAddSheet = false
                runCatching { cameraLauncher.launch(null) }
                    .onFailure { onShowMessage("Camera unavailable on this device") }
            },
            onAttachTab = { tab ->
                showAddSheet = false
                attachments.add(
                    SearchAttachment.TabContext(
                        id = UUID.randomUUID().toString(),
                        title = tab.title,
                        url = tab.url,
                        domain = tab.domain
                    )
                )
                onShowMessage("Attached tab ${tab.domain.ifBlank { tab.title }}")
            },
            onAskAboutPageClick = {
                showAddSheet = false
                composeMode = SearchComposeMode.ASK_PAGE
            },
            onAiModeClick = {
                showAddSheet = false
                composeMode = SearchComposeMode.AI_MODE
            },
            onFilesClick = {
                showAddSheet = false
                fileLauncher.launch(arrayOf("*/*"))
            },
            onCreateImagesClick = {
                showAddSheet = false
                composeMode = SearchComposeMode.CREATE_IMAGE
            },
            onCanvasClick = {
                showAddSheet = false
                composeMode = SearchComposeMode.CANVAS
            }
        )

        // Chromium drive_consent_dialog.xml loading overlay during attachment resolution
        DriveConsentDialogOverlay(
            visible = isImportingAttachment,
            scrimColor = if (isIncognito) Color(0x88000000) else Color(0x66FFFFFF)
        )
    }
}

private suspend fun fetchGoogleSuggestions(query: String): List<AutocompleteCandidate> = withContext(Dispatchers.IO) {
    val encoded = Uri.encode(query)
    val richResults = fetchRichChromeSuggestions(encoded)
    if (richResults.isNotEmpty()) return@withContext richResults

    runCatching {
        val url = URL("https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 3000
            readTimeout = 3000
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONArray(body)
                val suggestions = root.optJSONArray(1) ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until suggestions.length()) {
                        val s = suggestions.optString(i).trim()
                        if (s.isNotEmpty()) {
                            add(AutocompleteCandidate(title = s, matchKind = SuggestionMatchKind.SEARCH_SUGGEST))
                        }
                    }
                }
            } else {
                emptyList()
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(emptyList())
}

/**
 * Fetches Google's Chrome autocomplete payload (`client=chrome`) including rich entity
 * metadata (`google:suggesttype`, `google:suggestdetail` with title, subtitle, thumbnail URL,
 * and dominant background color hex) so rows like `"Higgsfield Inc." / "Company"` render
 * natively through `EntitySuggestionProcessor`.
 */
private fun fetchRichChromeSuggestions(encodedQuery: String): List<AutocompleteCandidate> = runCatching {
    val url = URL("https://suggestqueries.google.com/complete/search?client=chrome&q=$encodedQuery")
    val conn = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 3000
        readTimeout = 3000
        requestMethod = "GET"
        setRequestProperty(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        )
        setRequestProperty("Accept", "application/json, text/plain, */*")
    }
    try {
        if (conn.responseCode != 200) return@runCatching emptyList()
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONArray(body)
        val suggestions = root.optJSONArray(1) ?: return@runCatching emptyList()
        val descriptions = root.optJSONArray(2)
        val metadata = root.optJSONObject(4)
        val suggestTypes = metadata?.optJSONArray("google:suggesttype")
        val suggestDetails = metadata?.optJSONArray("google:suggestdetail")

        buildList {
            for (i in 0 until suggestions.length()) {
                val rawTitle = suggestions.optString(i).trim()
                if (rawTitle.isEmpty()) continue
                val typeStr = suggestTypes?.optString(i).orEmpty()
                val detailObj = suggestDetails?.optJSONObject(i)
                val detailTitle = detailObj?.optString("t")?.trim()?.takeIf { it.isNotEmpty() }
                val detailSubtitle = detailObj?.optString("a")?.trim()?.takeIf { it.isNotEmpty() }
                val fallbackDesc = descriptions?.optString(i)?.trim()?.takeIf { it.isNotEmpty() }
                val rawThumb = detailObj?.optString("i")?.trim()?.takeIf { it.isNotEmpty() }
                val normalizedThumb = EntitySuggestionProcessor.normalizeThumbnailUrl(rawThumb)
                val dominantHex = detailObj?.optString("dc")?.trim()?.takeIf { it.isNotEmpty() }

                val isNav = typeStr.equals("NAVIGATION", ignoreCase = true)
                val isEntity = typeStr.equals("ENTITY", ignoreCase = true) ||
                    normalizedThumb != null ||
                    (!detailSubtitle.isNullOrBlank() && !isNav)

                val title = detailTitle ?: rawTitle
                val subtitle = detailSubtitle ?: fallbackDesc
                val matchKind = when {
                    isEntity -> SuggestionMatchKind.ENTITY
                    isNav -> SuggestionMatchKind.NAVSUGGEST
                    else -> SuggestionMatchKind.SEARCH_SUGGEST
                }
                add(
                    AutocompleteCandidate(
                        title = title,
                        subtitle = subtitle,
                        targetInput = if (isNav) rawTitle else title,
                        thumbnailUrl = normalizedThumb,
                        dominantColorHex = dominantHex,
                        isEntity = isEntity,
                        isDirectUrl = isNav,
                        matchKind = matchKind
                    )
                )
            }
        }
    } finally {
        conn.disconnect()
    }
}.getOrDefault(emptyList())

private fun extractSearchQueryFromUrl(rawUrl: String?): String? {
    if (rawUrl.isNullOrBlank()) return null
    return runCatching {
        val uri = Uri.parse(rawUrl)
        uri.getQueryParameter("q")?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()
}

private fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()
