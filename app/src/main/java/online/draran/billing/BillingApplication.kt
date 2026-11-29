package online.draran.billing

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import online.draran.billing.ui.FreeBillsInterstitialAds
import online.draran.billing.ui.FreeBillsSubscriptionManager
import online.draran.billing.ui.AdsSdkState
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltAndroidApp
class BillingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Configure App Check before any Firebase product SDK is used.
        FirebaseApp.initializeApp(this)
        val appCheckProvider = if (BuildConfig.DEBUG) {
            DebugAppCheckProviderFactory.getInstance()
        } else {
            PlayIntegrityAppCheckProviderFactory.getInstance()
        }
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(appCheckProvider)
        FreeBillsSubscriptionManager.initialize(this)
        // Initialize Google's current Next-Gen Mobile Ads SDK off the main thread.
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(
                this@BillingApplication,
                InitializationConfig.Builder("ca-app-pub-2409245129826558~7925492280").build(),
            ) {
                AdsSdkState.markInitialized()
                FreeBillsInterstitialAds.start(BuildConfig.DEBUG)
            }
        }
    }
}
