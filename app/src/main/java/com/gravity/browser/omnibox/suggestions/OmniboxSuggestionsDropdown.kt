package com.gravity.browser.omnibox.suggestions

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.R
import com.gravity.browser.omnibox.styles.OmniboxResourceProvider
import com.gravity.browser.omnibox.styles.OmniboxResourceTokens
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Constants mirroring `org.chromium.chrome.browser.omnibox.suggestions.OmniboxSuggestionsDropdown`. */
object OmniboxSuggestionsDropdownConstants {
    /**
     * Exact delay used by Chromium to defer the accessibility announcement for list content so
     * that UrlBar and soft keyboard announcements finish first.
     */
    const val LIST_COMPOSITION_ACCESSIBILITY_ANNOUNCEMENT_DELAY_MS: Long = 1500L
}

/** Port of Chromium's `SelectionController.TraversalMode`. */
enum class DropdownTraversalMode {
    WRAPPING_WITH_SENTINEL,
    WRAPPING_WITHOUT_SENTINEL,
    NON_WRAPPING
}

/**
 * Pure-Kotlin port of Chromium's `OmniboxSuggestionsDropdown.SuggestionLayoutScrollListener`.
 *
 * Manages keyboard show/hide transitions in response to vertical scroll deltas:
 * - On scroll down from top when content can satisfy the request, hides the keyboard once per
 *   gesture and returns `0` to suppress the scroll action on the transition frame.
 * - On overscroll up at the top (`resultingDeltaY > requestedDeltaY`), shows the keyboard once
 *   per gesture.
 * - In all other cases, leaves keyboard state untouched and returns `resultingDeltaY`.
 */
class SuggestionScrollRules(
    private var onScrollDownHideKeyboard: (() -> Unit)? = null,
    private var onOverscrolledToTopShowKeyboard: (() -> Unit)? = null,
    private var onResetScrollToTop: (() -> Unit)? = null
) {
    var isScrolledToTop: Boolean = true
        private set

    var hasCurrentGestureAffectedKeyboardState: Boolean = false
        private set

    fun setListeners(
        onScrollDownHideKeyboard: (() -> Unit)? = this.onScrollDownHideKeyboard,
        onOverscrolledToTopShowKeyboard: (() -> Unit)? = this.onOverscrolledToTopShowKeyboard,
        onResetScrollToTop: (() -> Unit)? = this.onResetScrollToTop
    ) {
        this.onScrollDownHideKeyboard = onScrollDownHideKeyboard
        this.onOverscrolledToTopShowKeyboard = onOverscrolledToTopShowKeyboard
        this.onResetScrollToTop = onResetScrollToTop
    }

    /**
     * Exact port of `SuggestionLayoutScrollListener.updateKeyboardVisibilityAndScroll`.
     *
     * @param resultingDeltaY Scroll distance the list intends to scroll (`+` down, `-` up).
     * @param requestedDeltaY Scroll distance requested by the user (`+` down, `-` up).
     * @return `resultingDeltaY` if permitted, or `0` when suppressed during shown->hidden transition.
     */
    fun updateKeyboardVisibilityAndScroll(resultingDeltaY: Int, requestedDeltaY: Int): Int {
        if (hasCurrentGestureAffectedKeyboardState) return resultingDeltaY

        val newIsScrolledToTop = resultingDeltaY > requestedDeltaY
        if (isScrolledToTop == newIsScrolledToTop) return resultingDeltaY

        isScrolledToTop = newIsScrolledToTop
        hasCurrentGestureAffectedKeyboardState = true

        if (isScrolledToTop) {
            onOverscrolledToTopShowKeyboard?.invoke()
        } else {
            onScrollDownHideKeyboard?.invoke()
            return 0
        }
        return resultingDeltaY
    }

    /** Resets per-gesture keyboard transition lock (`ACTION_DOWN` / `ACTION_UP` / gesture end). */
    fun onNewGesture() {
        hasCurrentGestureAffectedKeyboardState = false
    }

    /** Resets the scroll tracker when suggestions are shown, hidden, or list count changes. */
    fun resetScrollState() {
        isScrolledToTop = true
        hasCurrentGestureAffectedKeyboardState = false
        onResetScrollToTop?.invoke()
    }
}

/**
 * Pure-Kotlin port of Chromium's `RecyclerViewSelectionController` backing
 * `OmniboxSuggestionsDropdown` keyboard navigation (`ArrowDown`/`ArrowUp`, `Tab`/`Shift+Tab`).
 */
class DropdownSelectionController(
    private var selectionMode: DropdownTraversalMode = DropdownTraversalMode.WRAPPING_WITH_SENTINEL
) {
    private var itemCount: Int = 0
    private var selectedIndex: Int? = null

    fun getItemCount(): Int = itemCount

    fun setItemCount(count: Int) {
        val clamped = count.coerceAtLeast(0)
        itemCount = clamped
        val current = selectedIndex
        if (current != null && current >= clamped) {
            selectedIndex = null
        }
    }

    fun getSelectionMode(): DropdownTraversalMode = selectionMode

    fun setSelectionMode(mode: DropdownTraversalMode) {
        selectionMode = mode
        resetSelection()
    }

    /** Index of currently keyboard-selected item, or `null` when parked at sentinel. */
    fun getSelectedIndex(): Int? = selectedIndex

    fun isParkedAtSentinel(): Boolean = selectedIndex == null

    fun isFirstItemSelected(): Boolean = selectedIndex == 0

    fun isLastItemSelected(): Boolean =
        selectedIndex != null && itemCount > 0 && selectedIndex == itemCount - 1

    fun setPosition(position: Int?): Boolean {
        if (position == null) {
            selectedIndex = null
            return true
        }
        if (position !in 0 until itemCount) return false
        selectedIndex = position
        return true
    }

    fun selectFirstItem(): Boolean {
        if (itemCount == 0) return false
        return setPosition(0)
    }

    fun selectLastItem(): Boolean {
        if (itemCount == 0) return false
        return setPosition(itemCount - 1)
    }

    fun resetSelection() {
        selectedIndex = null
    }

    /** Moves down using configured `selectionMode` (default: `WRAPPING_WITH_SENTINEL`). */
    fun selectNextItem(): Boolean {
        if (itemCount == 0) return false
        val current = selectedIndex
        return when (selectionMode) {
            DropdownTraversalMode.WRAPPING_WITH_SENTINEL -> {
                selectedIndex = when {
                    current == null -> 0
                    current + 1 >= itemCount -> null
                    else -> current + 1
                }
                true
            }
            DropdownTraversalMode.WRAPPING_WITHOUT_SENTINEL -> {
                selectedIndex = if (current == null || current + 1 >= itemCount) 0 else current + 1
                true
            }
            DropdownTraversalMode.NON_WRAPPING -> {
                when {
                    current == null -> {
                        selectedIndex = 0
                        true
                    }
                    current + 1 < itemCount -> {
                        selectedIndex = current + 1
                        true
                    }
                    else -> false
                }
            }
        }
    }

    /** Moves up using configured `selectionMode` (default: `WRAPPING_WITH_SENTINEL`). */
    fun selectPreviousItem(): Boolean {
        if (itemCount == 0) return false
        val current = selectedIndex
        return when (selectionMode) {
            DropdownTraversalMode.WRAPPING_WITH_SENTINEL -> {
                selectedIndex = when {
                    current == null -> itemCount - 1
                    current - 1 < 0 -> null
                    else -> current - 1
                }
                true
            }
            DropdownTraversalMode.WRAPPING_WITHOUT_SENTINEL -> {
                selectedIndex = if (current == null || current - 1 < 0) itemCount - 1 else current - 1
                true
            }
            DropdownTraversalMode.NON_WRAPPING -> {
                when {
                    current == null -> false
                    current - 1 >= 0 -> {
                        selectedIndex = current - 1
                        true
                    }
                    else -> {
                        selectedIndex = null
                        true
                    }
                }
            }
        }
    }

    /**
     * Tab forward traversal: never wraps internally so focus can leave the dropdown at the bottom
     * boundary (`LocationBarMediator` advances to next LocationBar element).
     */
    fun selectNextItemWithoutWrapping(): Boolean {
        if (itemCount == 0) return false
        val current = selectedIndex
        return when {
            current == null -> {
                selectedIndex = 0
                true
            }
            current + 1 < itemCount -> {
                selectedIndex = current + 1
                true
            }
            else -> false
        }
    }

    /**
     * Shift+Tab backward traversal: never wraps internally so focus can leave the dropdown at the
     * top sentinel boundary.
     */
    fun selectPreviousItemWithoutWrapping(): Boolean {
        if (itemCount == 0) return false
        val current = selectedIndex ?: return false
        selectedIndex = if (current - 1 >= 0) current - 1 else null
        return true
    }
}

/**
 * Jetpack Compose port of Chromium's `OmniboxSuggestionsDropdown.java`.
 *
 * Features ported from Chromium:
 * - Rounded "box-by-box" card margins, top/bottom padding, and 2dp inter-card gap from
 *   `OmniboxResourceProvider`
 * - `HeaderDecoration` padding (`22.dp` phone / `16.dp` desktop) and Incognito color tint
 * - `SuggestionLayoutScrollListener` keyboard hide-on-scroll (with transition-frame suppression)
 *   and show-on-overscroll-at-top via `NestedScrollConnection`
 * - `GestureObserver` (`onGesture(isGestureUp, timestampMs)`) & per-gesture scroll reset
 * - `NavigationListener` (`onNavigationStateChange(isParkedAtSentinel)`)
 * - Keyboard traversal (`ArrowDown`/`ArrowUp` wrapping with sentinel, `Tab`/`Shift+Tab`
 *   non-wrapping, `Enter` activation ignoring Shift/Alt modified Enter)
 * - Child vertical translation & alpha transform properties
 * - 1500ms debounced polite TalkBack announcement (`accessibility_omnibox_suggested_items`)
 */
@Composable
fun <T> OmniboxSuggestionsDropdown(
    items: List<T>,
    key: (index: Int, item: T) -> Any,
    resourceProvider: OmniboxResourceProvider,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    headerTitle: String? = null,
    headerColor: Color = Color(resourceProvider.getSuggestionSecondaryTextColor()),
    selectionMode: DropdownTraversalMode = DropdownTraversalMode.WRAPPING_WITH_SENTINEL,
    childVerticalTranslation: Float = 0f,
    childAlpha: Float = 1f,
    announcementEnabled: Boolean = true,
    onKeyboardVisibilityChange: ((showKeyboard: Boolean) -> Unit)? = null,
    onGesture: ((isGestureUp: Boolean, timestampMs: Long) -> Unit)? = null,
    onNavigationStateChange: ((isParkedAtSentinel: Boolean) -> Unit)? = null,
    onScrollOffsetChanged: ((firstVisibleIndex: Int, firstVisibleOffset: Int) -> Unit)? = null,
    onActivateItem: ((index: Int, item: T) -> Unit)? = null,
    testTag: String = "omnibox_suggestions_dropdown",
    itemContent: @Composable (index: Int, item: T, isKeyboardSelected: Boolean) -> Unit
) {
    val context = LocalContext.current

    val scrollRules = remember { SuggestionScrollRules() }
    LaunchedEffect(onKeyboardVisibilityChange, listState) {
        scrollRules.setListeners(
            onScrollDownHideKeyboard = { onKeyboardVisibilityChange?.invoke(false) },
            onOverscrolledToTopShowKeyboard = { onKeyboardVisibilityChange?.invoke(true) },
            onResetScrollToTop = null
        )
    }

    val selectionController = remember { DropdownSelectionController(selectionMode) }
    LaunchedEffect(selectionMode) {
        if (selectionController.getSelectionMode() != selectionMode) {
            selectionController.setSelectionMode(selectionMode)
        }
    }

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var selectionVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(items.size) {
        selectionController.setItemCount(items.size)
        selectedIndex = selectionController.getSelectedIndex()
        scrollRules.resetScrollState()
    }

    LaunchedEffect(
        listState.firstVisibleItemIndex,
        listState.firstVisibleItemScrollOffset
    ) {
        onScrollOffsetChanged?.invoke(
            listState.firstVisibleItemIndex,
            listState.firstVisibleItemScrollOffset
        )
    }

    // Keep keyboard-selected item scrolled into view, or scroll to top when parked at sentinel.
    LaunchedEffect(selectedIndex, selectionVersion) {
        val idx = selectedIndex
        if (idx != null && idx in items.indices) {
            listState.animateScrollToItem(idx)
        }
    }

    // Debounced 1500ms polite TalkBack announcement matching emitWindowContentChangedAnnouncement()
    var liveAnnouncement by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(items.size, announcementEnabled) {
        liveAnnouncement = null
        if (announcementEnabled && items.isNotEmpty()) {
            delay(OmniboxSuggestionsDropdownConstants.LIST_COMPOSITION_ACCESSIBILITY_ANNOUNCEMENT_DELAY_MS)
            liveAnnouncement = context.getString(
                R.string.accessibility_omnibox_suggested_items,
                items.size
            )
            delay(100L)
            liveAnnouncement = null
        }
    }

    val nestedScrollConnection = remember(listState, scrollRules) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // Scrolling down (Compose negative Y -> Chromium positive deltaY).
                if (available.y < 0f && listState.canScrollForward) {
                    val requestedDown = (-available.y).roundToInt().coerceAtLeast(1)
                    val permitted = scrollRules.updateKeyboardVisibilityAndScroll(
                        resultingDeltaY = requestedDown,
                        requestedDeltaY = requestedDown
                    )
                    if (permitted == 0) {
                        // Suppress scroll on the shown->hidden keyboard transition frame.
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // Compose positive available.y = overscroll up at top.
                if (available.y > 0f) {
                    val resultingDeltaY = (-consumed.y).roundToInt()
                    val requestedDeltaY = (-(consumed.y + available.y)).roundToInt()
                    scrollRules.updateKeyboardVisibilityAndScroll(
                        resultingDeltaY = resultingDeltaY,
                        requestedDeltaY = requestedDeltaY
                    )
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                scrollRules.onNewGesture()
                return Velocity.Zero
            }
        }
    }

    val sideSpacing = resourceProvider.getDropdownSideSpacing()
    val topPadding = resourceProvider.getDropdownTopPadding()
    val bottomPadding = resourceProvider.getDropdownBottomPadding()
    val headerStartPadding = resourceProvider.getHeaderStartPadding()

    fun notifySelectionChange() {
        val current = selectionController.getSelectedIndex()
        selectedIndex = current
        selectionVersion += 1
        onNavigationStateChange?.invoke(selectionController.isParkedAtSentinel())
    }

    val announcementModifier = if (liveAnnouncement != null) {
        Modifier.semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = liveAnnouncement.orEmpty()
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(announcementModifier)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val hasModifiers = event.isAltPressed || event.isShiftPressed
                when (event.key) {
                    Key.Tab -> {
                        val handled = if (event.isShiftPressed) {
                            selectionController.selectPreviousItemWithoutWrapping()
                        } else {
                            selectionController.selectNextItemWithoutWrapping()
                        }
                        notifySelectionChange()
                        handled
                    }
                    Key.DirectionDown -> {
                        selectionController.selectNextItem()
                        notifySelectionChange()
                        true
                    }
                    Key.DirectionUp -> {
                        selectionController.selectPreviousItem()
                        notifySelectionChange()
                        true
                    }
                    Key.Enter, Key.NumPadEnter -> {
                        if (hasModifiers || event.isCtrlPressed || event.isMetaPressed) {
                            false
                        } else {
                            val idx = selectionController.getSelectedIndex()
                            if (idx != null && idx in items.indices && onActivateItem != null) {
                                onActivateItem(idx, items[idx])
                                true
                            } else {
                                false
                            }
                        }
                    }
                    else -> false
                }
            }
            .pointerInput(scrollRules, onGesture) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    scrollRules.onNewGesture()
                    onGesture?.invoke(false, down.uptimeMillis)
                    val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    scrollRules.onNewGesture()
                    if (up != null) {
                        onGesture?.invoke(true, up.uptimeMillis)
                    }
                }
            }
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = sideSpacing,
                end = sideSpacing,
                top = topPadding,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(OmniboxResourceTokens.SuggestionCardGap),
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .graphicsLayer {
                    translationY = childVerticalTranslation
                    alpha = childAlpha
                }
                .testTag(testTag)
        ) {
            if (!headerTitle.isNullOrBlank()) {
                item(key = "__omnibox_section_header__") {
                    Text(
                        text = headerTitle,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.5.sp,
                        color = headerColor,
                        modifier = Modifier.padding(
                            start = (headerStartPadding - sideSpacing).coerceAtLeast(0.dp),
                            top = OmniboxResourceTokens.DividerVerticalPadding,
                            bottom = OmniboxResourceTokens.DividerVerticalPadding
                        )
                    )
                }
            }

            itemsIndexed(
                items = items,
                key = { idx, item -> key(idx, item) }
            ) { idx, item ->
                itemContent(idx, item, selectedIndex == idx)
            }
        }
    }
}
