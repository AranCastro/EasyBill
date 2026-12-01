package online.draran.billing.ui

import online.draran.billing.BuildConfig

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

@Composable
fun FreeBillsBannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val adsInitialized by AdsSdkState.initialized.collectAsState()
    val canRequestAds by FreeBillsConsentManager.canRequestAds.collectAsState()
    val isPremium by FreeBillsSubscriptionManager.isPremium.collectAsState()
    val entitlementLoaded by FreeBillsSubscriptionManager.entitlementLoaded.collectAsState()
    if (!canRequestAds || !entitlementLoaded || isPremium) return
    val adView = remember(context) { AdView(context) }
    val adUnitId = if (BuildConfig.DEBUG) {
        "ca-app-pub-3940256099942544/9214589741"
    } else {
        "ca-app-pub-2409245129826558/2449804321"
    }

    LaunchedEffect(adView, adUnitId, adsInitialized, canRequestAds) {
        if (!isPreview && canRequestAds && adsInitialized) {
            val density = context.resources.displayMetrics.density
            val widthDp = (context.resources.displayMetrics.widthPixels / density).toInt()
            val size = AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, widthDp)
            adView.loadAd(
                BannerAdRequest.Builder(adUnitId, size).build(),
                object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) = Unit
                    override fun onAdFailedToLoad(adError: LoadAdError) = Unit
                },
            )
        }
    }

    AndroidView(
        modifier = modifier.fillMaxWidth().wrapContentSize(),
        factory = { adView },
    )

    DisposableEffect(adView) {
        onDispose { adView.destroy() }
    }
}
