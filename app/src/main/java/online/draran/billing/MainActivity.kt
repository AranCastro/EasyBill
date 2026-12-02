package online.draran.billing

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.fragment.app.FragmentActivity
import android.os.SystemClock
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import online.draran.billing.core.designsystem.theme.BillingTheme
import online.draran.billing.core.designsystem.theme.isDark
import online.draran.billing.core.model.ThemeMode
import online.draran.billing.core.model.UserPreferences
import online.draran.billing.ui.BillingApp
import online.draran.billing.ui.LockScreen
import online.draran.billing.ui.AppLock
import online.draran.billing.notifications.FreeBillsMessagingService
import online.draran.billing.ui.FreeBillsAuthFlow
import online.draran.billing.ui.FreeBillsConsentManager
import com.google.firebase.auth.FirebaseAuth

@AndroidEntryPoint
// FragmentActivity: the fingerprint / screen-lock prompt (BiometricPrompt) needs it
class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // UMP consent is refreshed on every real app launch. JVM app-journey tests
        // deliberately bypass Firebase and all network-backed SDK initialization.
        if (!application.javaClass.name.contains("HiltTestApplication")) {
            FreeBillsConsentManager.gatherConsent(this)
        }

        // Keep the splash until the saved theme is loaded, so the app never flashes the wrong theme.
        // Also wait for the app lock setting, so a locked app never shows its data first.
        splash.setKeepOnScreenCondition { viewModel.uiState.value is MainUiState.Loading || viewModel.unlocked == null }

        setContent {
            // Hilt's JVM test application intentionally has no Firebase default app. Bypass only
            // the auth gate in that isolated test process so existing app journey tests can render
            // the real billing UI. The installed BillingApplication is never treated as a test.
            val isHiltTestApplication = application.javaClass.name.contains("HiltTestApplication")
            val privacyOptionsRequired by FreeBillsConsentManager.privacyOptionsRequired.collectAsStateWithLifecycle()
            val auth = remember { runCatching { FirebaseAuth.getInstance() }.getOrNull() }
            var signedIn by remember { mutableStateOf(isHiltTestApplication || auth?.currentUser != null) }
            androidx.compose.runtime.LaunchedEffect(signedIn) {
                if (signedIn && !isHiltTestApplication) {
                    viewModel.prepareCloudBackup()
                    FreeBillsMessagingService.syncTokenIfSignedIn(this@MainActivity)
                    if (
                        auth != null &&
                        android.os.Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                        !getSharedPreferences("freebills_push", MODE_PRIVATE).getBoolean("notification_prompted", false)
                    ) {
                        getSharedPreferences("freebills_push", MODE_PRIVATE).edit()
                            .putBoolean("notification_prompted", true).apply()
                        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
                    }
                } else if (!isHiltTestApplication) {
                    viewModel.resetCloudBackup()
                }
            }
            DisposableEffect(auth) {
                if (auth == null) {
                    onDispose { }
                } else {
                    val listener = FirebaseAuth.AuthStateListener {
                        signedIn = it.currentUser != null
                        if (it.currentUser != null && !isHiltTestApplication) FreeBillsMessagingService.syncTokenIfSignedIn(this@MainActivity)
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }
            }
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val ready = state as? MainUiState.Ready
            val preferences = ready?.preferences ?: UserPreferences()
            val dark = preferences.themeMode.isDark()

            SystemBarsFollowTheme(dark)

            // With the app lock on, the screen must not leak bills through screenshots, screen recording or the recent-apps picture
            androidx.compose.runtime.LaunchedEffect(preferences.appLock) {
                if (preferences.appLock) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!preferences.appLock)
            }

            BillingTheme(themeMode = preferences.themeMode, dynamicColor = preferences.dynamicColor) {
                // The lock covers the app instead of replacing it, so a half-made bill is still there after unlocking
                val locked = signedIn && preferences.appLock && viewModel.unlocked == false && AppLock.canAuthenticate(this)
                if (ready != null) Box(if (locked) Modifier.clearAndSetSemantics {} else Modifier) {
                    when {
                        auth == null && !isHiltTestApplication -> androidx.compose.material3.Text(
                            "FreeBills could not connect to Firebase. Check the app configuration and try again.",
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        )
                        signedIn && (isHiltTestApplication || viewModel.cloudReady) -> BillingApp(
                            onboarded = ready.onboarded,
                            businessType = ready.businessType,
                            isDarkTheme = dark,
                            onToggleTheme = { viewModel.setThemeMode(if (dark) ThemeMode.LIGHT else ThemeMode.DARK) },
                            versionName = BuildConfig.VERSION_NAME,
                            onSignOut = {
                                FreeBillsMessagingService.removeTokenForCurrentUser(this@MainActivity) {
                                    FirebaseAuth.getInstance().signOut()
                                }
                            },
                            privacyOptionsRequired = privacyOptionsRequired,
                            onPrivacyOptions = { FreeBillsConsentManager.showPrivacyOptions(this@MainActivity) },
                        )
                        signedIn && viewModel.cloudSyncFailed -> androidx.compose.foundation.layout.Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                        ) {
                            androidx.compose.material3.Text("Connect to the internet to verify and restore your cloud backup. Your existing data will not be replaced until verification succeeds.")
                            androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
                            androidx.compose.material3.Button(onClick = { viewModel.retryCloudBackup() }) {
                                androidx.compose.material3.Text("Retry")
                            }
                        }
                        signedIn -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            androidx.compose.material3.CircularProgressIndicator()
                        }
                        else -> FreeBillsAuthFlow(onAuthenticated = { signedIn = auth?.currentUser != null })
                    }
                }
                // A text field under the lock must not keep the keyboard open
                if (locked) androidx.compose.ui.platform.LocalFocusManager.current.clearFocus()
                if (locked) LockScreen(onUnlock = { AppLock.prompt(this, onSuccess = viewModel::unlock) }, onLeave = ::finish)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onReturn(SystemClock.elapsedRealtime(), (viewModel.uiState.value as? MainUiState.Ready)?.preferences?.appLock == true)
    }

    override fun onStop() {
        super.onStop()
        viewModel.backgroundAt = SystemClock.elapsedRealtime()
    }

    /** Status and navigation bar icons follow the app theme, not only the phone's setting. */
    @Composable
    private fun SystemBarsFollowTheme(dark: Boolean) {
        DisposableEffect(dark) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
            )
            onDispose {}
        }
    }

    private companion object {
        // Same defaults as androidx.activity for 3-button navigation bars
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
