package io.appfactory.verdantpulse

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.verdantpulse.platform.AppLocaleManager
import io.appfactory.verdantpulse.ui.AppRoot
import io.appfactory.verdantpulse.ui.VerdantTab

class MainActivity : ComponentActivity() {
    private var pendingStartTab by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingStartTab = intent?.getStringExtra(EXTRA_START_TAB)
        }
        enableEdgeToEdge()
        setContent {
            AppRoot(
                initialTabRoute = VerdantTab.CARE.route,
                requestedTabRoute = pendingStartTab,
                onConsumeRequestedTab = { pendingStartTab = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_START_TAB)?.let { tab ->
            pendingStartTab = tab
        }
    }

    companion object {
        const val EXTRA_START_TAB = "extra_start_tab"
    }
}
