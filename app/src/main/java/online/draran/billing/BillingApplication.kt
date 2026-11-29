package online.draran.billing

import android.app.Application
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
