package online.draran.billing

import android.app.Application
import com.google.firebase.FirebaseApp
import dagger.hilt.android.HiltAndroidApp
import online.draran.billing.ui.FreeBillsSubscriptionManager

@HiltAndroidApp
class BillingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Configure App Check before any Firebase product SDK is used.
        FirebaseApp.initializeApp(this)
        installFreeBillsAppCheckProvider()
        // Billing entitlement is checked independently of ads consent.
        // AdMob is initialized only after UMP allows ad requests in MainActivity.
        FreeBillsSubscriptionManager.initialize(this)
    }
}
