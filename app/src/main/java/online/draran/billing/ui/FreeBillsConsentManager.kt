package online.draran.billing.ui

import android.app.Activity
import android.content.Context
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import online.draran.billing.BuildConfig
import online.draran.billing.R
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns the UMP consent gate. No banner or interstitial request may be made until
 * UMP reports canRequestAds() for the current consent state.
 */
object FreeBillsConsentManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val adsInitializationStarted = AtomicBoolean(false)

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired

    @Volatile
    private var consentInformation: ConsentInformation? = null

    /** Call once from each real app launch, before any ad request is started. */
    fun gatherConsent(activity: Activity) {
        val information = runCatching {
            UserMessagingPlatform.getConsentInformation(activity)
        }.getOrNull() ?: return
        consentInformation = information

        val requestParameters = ConsentRequestParameters.Builder().build()
        runCatching {
            information.requestConsentInfoUpdate(
                activity,
                requestParameters,
                {
                    updatePrivacyOptionsRequirement(information)
                    // A previous session may already have valid consent. Check now, then
                    // check again after any form shown in this session.
                    applyCurrentConsent(activity.applicationContext, information)
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        runCatching {
                            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                                updatePrivacyOptionsRequirement(information)
                                applyCurrentConsent(activity.applicationContext, information)
                            }
                        }
                    }
                },
                {
                    // UMP retains the previous session's status when an update fails.
                    // Ads are allowed only if that cached status explicitly permits them.
                    updatePrivacyOptionsRequirement(information)
                    applyCurrentConsent(activity.applicationContext, information)
                },
            )
        }
    }

    /** Called by the visible Settings > Legal > Privacy choices entry point. */
    fun showPrivacyOptions(activity: Activity) {
        val information = consentInformation
            ?: runCatching { UserMessagingPlatform.getConsentInformation(activity) }
                .getOrNull()
                ?.also { consentInformation = it }
            ?: return

        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) {
                updatePrivacyOptionsRequirement(information)
                applyCurrentConsent(activity.applicationContext, information)
            }
        }
    }

    private fun updatePrivacyOptionsRequirement(information: ConsentInformation) {
        _privacyOptionsRequired.value =
            information.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun applyCurrentConsent(context: Context, information: ConsentInformation) {
        val allowed = information.canRequestAds()
        _canRequestAds.value = allowed
        if (allowed) {
            initializeAdsOnce(context.applicationContext)
        } else {
            // Consent can be withdrawn from Privacy choices at any time.
            // Destroy the active preloader so it cannot keep issuing ad requests.
            FreeBillsInterstitialAds.stop()
        }
    }

    private fun initializeAdsOnce(context: Context) {
        if (!adsInitializationStarted.compareAndSet(false, true)) return

        scope.launch(Dispatchers.IO) {
            try {
                MobileAds.initialize(
                    context,
                    InitializationConfig.Builder(context.getString(R.string.admob_app_id)).build(),
                ) {
                    AdsSdkState.markInitialized()
                    scope.launch {
                        // Do not preload ads until the Play Billing entitlement has been
                        // checked; premium users must not generate ad requests.
                        FreeBillsSubscriptionManager.entitlementLoaded.first { it }
                        if (
                            canRequestAds.value &&
                            !FreeBillsSubscriptionManager.isPremium.value
                        ) {
                            FreeBillsInterstitialAds.start(BuildConfig.DEBUG)
                        }
                    }
                }
            } catch (_: Exception) {
                adsInitializationStarted.set(false)
            }
        }
    }
}
