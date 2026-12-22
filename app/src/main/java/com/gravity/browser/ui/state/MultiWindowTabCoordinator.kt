package com.gravity.browser.ui.state

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import com.gravity.browser.MainActivity
import com.gravity.browser.model.OpenTab
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Process-wide Multi-Window Tab Coordinator for Gravity Browser.
 *
 * Mirrors Chromium's `MultiWindowUtils` / `TabReparenting` behavior across Android
 * multi-window `MainActivity` instances:
 *  - Tracks all live browser windows and their `BrowserStateHolder` tab models
 *  - Supports moving regular or incognito tabs to a new adjacent Android window
 *  - Supports moving tabs back and forth between existing windows without losing tab state
 *  - Handles moving the last incognito tab and finishing empty secondary windows cleanly
 */
object MultiWindowTabCoordinator {

    const val EXTRA_WINDOW_ID = "com.gravity.browser.extra.WINDOW_ID"

    private val nextWindowId = AtomicInteger(1)
    private val windows = ConcurrentHashMap<Int, BrowserStateHolder>()
    private val activities = ConcurrentHashMap<Int, WeakReference<Activity>>()
    private val pendingInitialTabs = ConcurrentHashMap<Int, OpenTab>()

    fun allocateWindowId(): Int = nextWindowId.getAndIncrement()

    fun registerWindow(windowId: Int, state: BrowserStateHolder) {
        windows[windowId] = state
    }

    fun unregisterWindow(windowId: Int) {
        windows.remove(windowId)
        activities.remove(windowId)
        pendingInitialTabs.remove(windowId)
    }

    fun registerActivity(windowId: Int, activity: Activity) {
        activities[windowId] = WeakReference(activity)
    }

    fun unregisterActivity(windowId: Int, activity: Activity) {
        val current = activities[windowId]?.get()
        if (current == null || current === activity) {
            activities.remove(windowId)
        }
    }

    fun getWindowState(windowId: Int): BrowserStateHolder? = windows[windowId]

    fun getOtherWindowIds(currentWindowId: Int): List<Int> =
        windows.keys.filter { it != currentWindowId }.sorted()

    fun activeWindowCount(): Int = windows.size

    fun consumePendingInitialTab(windowId: Int): OpenTab? = pendingInitialTabs.remove(windowId)

    /**
     * Moves [tabId] out of [sourceWindowId] into a newly allocated window ID and stores it
     * as the pending initial tab for that new window.
     *
     * Returns `(destWindowId, movedTab)` or `null` if the source window/tab does not exist.
     */
    fun moveTabToNewWindow(sourceWindowId: Int, tabId: String): Pair<Int, OpenTab>? {
        val source = windows[sourceWindowId] ?: return null
        val movedTab = source.detachTabForWindowMove(tabId) ?: return null
        val destWindowId = allocateWindowId()
        pendingInitialTabs[destWindowId] = movedTab
        finishWindowIfEmptySecondary(sourceWindowId)
        return destWindowId to movedTab
    }

    /**
     * Moves [tabId] directly from [sourceWindowId] into an already-open [destWindowId].
     * Preserves regular vs incognito model state in both windows.
     */
    fun moveTabToOtherWindow(
        sourceWindowId: Int,
        destWindowId: Int,
        tabId: String
    ): Boolean {
        if (sourceWindowId == destWindowId) return false
        val source = windows[sourceWindowId] ?: return false
        val dest = windows[destWindowId] ?: return false
        val movedTab = source.detachTabForWindowMove(tabId) ?: return false
        dest.attachMovedTab(movedTab, makeActive = true)
        finishWindowIfEmptySecondary(sourceWindowId)
        return true
    }

    /**
     * Moves [tabId] from [sourceWindowId] to another open window if one exists,
     * otherwise allocates a new window and launches a real adjacent multi-window `MainActivity`.
     *
     * Returns a user-facing status message describing what happened.
     */
    fun moveTabToOtherOrNewWindow(
        context: Context,
        sourceWindowId: Int,
        tabId: String
    ): String {
        val otherWindowId = getOtherWindowIds(sourceWindowId).firstOrNull()
        if (otherWindowId != null) {
            val moved = moveTabToOtherWindow(sourceWindowId, otherWindowId, tabId)
            if (moved) {
                bringWindowToFront(otherWindowId)
                return "Moved tab to Window $otherWindowId"
            }
            return "Could not move tab"
        }

        val result = moveTabToNewWindow(sourceWindowId, tabId) ?: return "Could not move tab"
        val (destWindowId, _) = result
        launchNewWindowActivity(context, destWindowId)
        return "Moved tab to new window"
    }

    fun launchNewWindowActivity(context: Context, destWindowId: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_WINDOW_ID, destWindowId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun bringWindowToFront(windowId: Int) {
        val act = activities[windowId]?.get() ?: return
        if (!act.isFinishing && !act.isDestroyed) {
            val intent = Intent(act, MainActivity::class.java).apply {
                putExtra(EXTRA_WINDOW_ID, windowId)
                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
            runCatching { act.startActivity(intent) }
        }
    }

    private fun finishWindowIfEmptySecondary(windowId: Int) {
        val state = windows[windowId] ?: return
        if (state.tabs.isEmpty() && windows.size > 1) {
            val act = activities[windowId]?.get()
            if (act != null && !act.isFinishing && !act.isDestroyed) {
                act.finish()
            }
        }
    }

    /** Clears all state for isolated unit tests. */
    internal fun resetForTests() {
        windows.clear()
        activities.clear()
        pendingInitialTabs.clear()
        nextWindowId.set(1)
    }
}
