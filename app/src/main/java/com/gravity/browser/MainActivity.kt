package com.gravity.browser

import android.app.UiModeManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gravity.browser.ui.screens.BrowserHomeScreen
import com.gravity.browser.ui.state.MultiWindowTabCoordinator
import com.gravity.browser.ui.theme.QuickBrowseTheme

class MainActivity : ComponentActivity() {

    private var windowId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val uiMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            if (uiMode != Configuration.UI_MODE_NIGHT_NO) {
                getSystemService(UiModeManager::class.java)
                    ?.setApplicationNightMode(UiModeManager.MODE_NIGHT_NO)
            }
        }
        super.onCreate(savedInstanceState)

        windowId = savedInstanceState?.getInt(KEY_WINDOW_ID, -1)?.takeIf { it > 0 }
            ?: intent?.getIntExtra(MultiWindowTabCoordinator.EXTRA_WINDOW_ID, -1)?.takeIf { it > 0 }
            ?: MultiWindowTabCoordinator.allocateWindowId()
        val initialMovedTab = MultiWindowTabCoordinator.consumePendingInitialTab(windowId)
        MultiWindowTabCoordinator.registerActivity(windowId, this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            QuickBrowseTheme {
                BrowserHomeScreen(
                    windowId = windowId,
                    initialMovedTab = initialMovedTab
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (windowId > 0) {
            outState.putInt(KEY_WINDOW_ID, windowId)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (windowId > 0) {
            MultiWindowTabCoordinator.unregisterActivity(windowId, this)
            if (isFinishing) {
                MultiWindowTabCoordinator.unregisterWindow(windowId)
            }
        }
    }

    companion object {
        private const val KEY_WINDOW_ID = "gravity_window_id"
    }
}
