package net.dkly.cheerscroll

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import net.dkly.cheerscroll.ui.theme.CheerScrollTheme

/**
 * Single activity for CheerScroll. Orientation is locked to landscape and config changes
 * are absorbed in the manifest, so this activity is never recreated while in use — the
 * frame loop and IME survive a 180° flip. Here we just arm the window: keep the screen on,
 * draw into display cutouts, and go immersive.
 */
class MainActivity : ComponentActivity() {
    // Apply the in-app language before any resources resolve.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(wrapLocale(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBars()

        setContent {
            CheerScrollTheme {
                CheerScrollApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // System bars creep back after IME/dialogs/backgrounding — re-hide on regaining focus.
        if (hasFocus) hideSystemBars()
    }
}
