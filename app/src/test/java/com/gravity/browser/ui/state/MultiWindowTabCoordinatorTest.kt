package com.gravity.browser.ui.state

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pure JVM unit tests mirroring Chromium's TabSwitcherMultiWindowTest scenarios for
 * Gravity Browser's native multi-window tab coordinator and tab models.
 */
class MultiWindowTabCoordinatorTest {

    @Before
    fun setUp() {
        MultiWindowTabCoordinator.resetForTests()
    }

    @After
    fun tearDown() {
        MultiWindowTabCoordinator.resetForTests()
    }

    @Test
    fun testMoveTabsAcrossWindow_GTS_WithoutGroup() {
        // Window 1 starts with 1 initial regular tab; add 3 more regular tabs (4 total)
        // and 3 incognito tabs (matching the Chromium multi-window test setup).
        val window1Id = MultiWindowTabCoordinator.allocateWindowId()
        val window1 = BrowserStateHolder(windowId = window1Id)
        MultiWindowTabCoordinator.registerWindow(window1Id, window1)

        repeat(3) { idx ->
            window1.createNewTab(url = "https://example.com/regular-$idx", isIncognito = false)
        }
        val incog1 = window1.createNewTab(url = "https://example.com/incog-1", isIncognito = true)
        val incog2 = window1.createNewTab(url = "https://example.com/incog-2", isIncognito = true)
        window1.createNewTab(url = "https://example.com/incog-3", isIncognito = true)

        assertEquals(4, window1.regularTabs.size)
        assertEquals(3, window1.incognitoTabs.size)

        // Switch to the incognito tab switcher pane.
        assertTrue(window1.switchTabModel(incognito = true))
        assertTrue(window1.isIncognitoModelActive)

        // Move the first incognito tab to a newly allocated second browser window.
        val firstMove = MultiWindowTabCoordinator.moveTabToNewWindow(window1Id, incog1.id)
        assertNotNull(firstMove)
        val window2Id = firstMove!!.first
        val pendingInitialTab = MultiWindowTabCoordinator.consumePendingInitialTab(window2Id)
        assertNotNull(pendingInitialTab)
        assertEquals(incog1.id, pendingInitialTab!!.id)

        val window2 = BrowserStateHolder(
            windowId = window2Id,
            initialMovedTab = pendingInitialTab
        )
        MultiWindowTabCoordinator.registerWindow(window2Id, window2)

        assertEquals(2, MultiWindowTabCoordinator.activeWindowCount())
        assertEquals(listOf(window2Id), MultiWindowTabCoordinator.getOtherWindowIds(window1Id))
        assertEquals(listOf(window1Id), MultiWindowTabCoordinator.getOtherWindowIds(window2Id))

        // Move a second incognito tab from Window 1 into Window 2.
        assertTrue(MultiWindowTabCoordinator.moveTabToOtherWindow(window1Id, window2Id, incog2.id))

        // Verify counts: Window 1 -> (4 regular, 1 incognito); Window 2 -> (0 regular, 2 incognito).
        assertEquals(4, window1.regularTabs.size)
        assertEquals(1, window1.incognitoTabs.size)
        assertEquals(0, window2.regularTabs.size)
        assertEquals(2, window2.incognitoTabs.size)
        assertTrue(window2.isIncognitoModelActive)

        // Move one incognito tab back from Window 2 to Window 1.
        assertTrue(MultiWindowTabCoordinator.moveTabToOtherWindow(window2Id, window1Id, incog2.id))

        // Verify counts: Window 1 -> (4 regular, 2 incognito); Window 2 -> (0 regular, 1 incognito).
        assertEquals(4, window1.regularTabs.size)
        assertEquals(2, window1.incognitoTabs.size)
        assertEquals(0, window2.regularTabs.size)
        assertEquals(1, window2.incognitoTabs.size)

        // Switch Window 1 back to regular tab model and close Window 2 cleanly.
        assertTrue(window1.switchTabModel(incognito = false))
        assertFalse(window1.isIncognitoModelActive)

        MultiWindowTabCoordinator.unregisterWindow(window2Id)
        assertEquals(1, MultiWindowTabCoordinator.activeWindowCount())
        assertTrue(MultiWindowTabCoordinator.getOtherWindowIds(window1Id).isEmpty())
    }

    @Test
    fun testMoveLastIncognitoTab_fallsBackToRegularModelInSourceWindow() {
        val window1Id = MultiWindowTabCoordinator.allocateWindowId()
        val window1 = BrowserStateHolder(windowId = window1Id)
        MultiWindowTabCoordinator.registerWindow(window1Id, window1)

        val onlyIncognito = window1.createNewTab(
            url = "https://private.example.org",
            isIncognito = true
        )
        assertEquals(1, window1.regularTabs.size)
        assertEquals(1, window1.incognitoTabs.size)
        assertTrue(window1.isIncognitoModelActive)

        val moveResult = MultiWindowTabCoordinator.moveTabToNewWindow(window1Id, onlyIncognito.id)
        assertNotNull(moveResult)
        val window2Id = moveResult!!.first
        val movedTab = MultiWindowTabCoordinator.consumePendingInitialTab(window2Id)
        assertNotNull(movedTab)

        val window2 = BrowserStateHolder(windowId = window2Id, initialMovedTab = movedTab)
        MultiWindowTabCoordinator.registerWindow(window2Id, window2)

        // Source window should now have 0 incognito tabs and fall back to its regular tab model.
        assertEquals(1, window1.regularTabs.size)
        assertEquals(0, window1.incognitoTabs.size)
        assertFalse(window1.isIncognitoModelActive)

        // Destination window should contain the moved incognito tab and have incognito active.
        assertEquals(0, window2.regularTabs.size)
        assertEquals(1, window2.incognitoTabs.size)
        assertTrue(window2.isIncognitoModelActive)
        assertEquals("https://private.example.org", window2.activeTab?.url)
    }

    @Test
    fun testMoveRegularTabPreservesStateWithoutRecordingRecentlyClosed() {
        val window1Id = MultiWindowTabCoordinator.allocateWindowId()
        val window1 = BrowserStateHolder(windowId = window1Id)
        MultiWindowTabCoordinator.registerWindow(window1Id, window1)

        val articleTab = window1.createNewTab(
            url = "https://developer.android.com/guide/topics/large-screens/multi-window-support",
            isIncognito = false
        )
        assertEquals(2, window1.regularTabs.size)

        val moveResult = MultiWindowTabCoordinator.moveTabToNewWindow(window1Id, articleTab.id)
        assertNotNull(moveResult)
        val window2Id = moveResult!!.first
        val movedTab = MultiWindowTabCoordinator.consumePendingInitialTab(window2Id)
        val window2 = BrowserStateHolder(windowId = window2Id, initialMovedTab = movedTab)
        MultiWindowTabCoordinator.registerWindow(window2Id, window2)

        assertEquals(1, window1.regularTabs.size)
        assertTrue(window1.recentlyClosed.isEmpty())
        assertEquals(1, window2.regularTabs.size)
        assertEquals(articleTab.url, window2.activeTab?.url)
        assertFalse(window2.isIncognitoModelActive)
    }
}
