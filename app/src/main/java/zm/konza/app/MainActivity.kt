package zm.konza.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import zm.konza.app.core.designsystem.KonzaAppTheme
import zm.konza.app.core.designsystem.OfflineBanner
import zm.konza.app.core.util.NetworkMonitor
import zm.konza.app.data.local.PreferencesManager
import zm.konza.app.data.local.ThemePreference
import zm.konza.app.ui.navigation.KonzaAppRoot
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    @Inject
    lateinit var networkMonitor: NetworkMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialJobId = intent?.getStringExtra("jobId")

        setContent {
            val themePref by preferencesManager.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.SYSTEM
            )
            val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle(initialValue = true)

            val darkTheme = when (themePref) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            KonzaAppTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OfflineBanner(isOffline = !isOnline)
                        KonzaAppRoot(
                            initialJobId = initialJobId,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
