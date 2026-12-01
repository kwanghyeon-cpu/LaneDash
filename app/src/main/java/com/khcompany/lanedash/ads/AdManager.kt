package com.khcompany.lanedash.ads

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

private const val TAG = "AdManager"

// Real ad units (lanedash-2cc5d's AdMob app) — these now serve real ads and can earn real
// revenue/spend real budget, unlike Google's sample/test IDs used earlier in development.
private const val INTERSTITIAL_UNIT_ID = "ca-app-pub-4172722948933624/4089165611"
private const val REWARDED_UNIT_ID = "ca-app-pub-4172722948933624/3760581296"

// Google's official sample units, used for debuggable builds so development and testing
// never generate real impressions/clicks on the live ad units (an AdMob policy risk).
private const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
private const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

// Hashed device ids (printed by UMP in logcat) allowed to fake their region in debug builds; emulators need none.
private val UMP_TEST_DEVICE_IDS = emptyList<String>()

/**
 * Thin wrapper around the Google Mobile Ads SDK: an interstitial for the occasional
 * game-over screen, and a rewarded ad for the one-per-run "continue" option. Always keeps
 * one of each preloaded so showing one is instant when the moment actually comes.
 */
class AdManager(context: Context) {
    private val appContext = context.applicationContext
    private val debuggable = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    private val interstitialUnitId = if (debuggable) TEST_INTERSTITIAL_UNIT_ID else INTERSTITIAL_UNIT_ID
    private val rewardedUnitId = if (debuggable) TEST_REWARDED_UNIT_ID else REWARDED_UNIT_ID
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var sdkInitialized = false

    private val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)

    /** True where the law asks for a way back into the consent choices (EEA, UK…); shows the pause-menu entry. */
    var privacyOptionsRequired by mutableStateOf(false)
        private set

    /**
     * Asks Google's consent service whether this player needs the GDPR message (EEA, UK, Switzerland), shows it
     * when needed, and starts the ads SDK only once ads may be requested. Outside those regions nothing is shown
     * and ads start right away. The message itself is set up in AdMob → Privacy & messaging.
     */
    fun init(activity: Activity) {
        consentInformation.requestConsentInfoUpdate(
            activity,
            consentRequestParameters(activity),
            {
                Log.i(TAG, "consent status=${consentInformation.consentStatus} formAvailable=${consentInformation.isConsentFormAvailable}")
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "consent form: ${error.message}")
                    Log.i(TAG, "consent done status=${consentInformation.consentStatus} canRequestAds=${consentInformation.canRequestAds()}")
                    updatePrivacyOptions()
                    if (consentInformation.canRequestAds()) startSdk()
                }
            },
            { error -> Log.w(TAG, "consent info update failed: ${error.message}") },
        )
        // A choice made on an earlier launch lets ads start without waiting for the network round trip.
        if (consentInformation.canRequestAds()) startSdk()
        updatePrivacyOptions()
    }

    /**
     * Debug builds only: `adb shell am start -n com.khcompany.lanedash/.MainActivity --es ump_geo eea` pretends the
     * device is in the EEA (`--ez ump_reset true` also forgets an earlier choice), so the consent message can be
     * checked from Korea. Emulators count as UMP test devices; a phone needs its hashed id from logcat in
     * [UMP_TEST_DEVICE_IDS]. Release builds ignore all of this.
     */
    private fun consentRequestParameters(activity: Activity): ConsentRequestParameters {
        val builder = ConsentRequestParameters.Builder()
        if (!debuggable) return builder.build()
        if (activity.intent.getBooleanExtra("ump_reset", false)) consentInformation.reset()
        val geography = when (activity.intent.getStringExtra("ump_geo")) {
            "eea" -> ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA
            "other" -> ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_NOT_EEA
            else -> return builder.build()
        }
        val debug = ConsentDebugSettings.Builder(activity).setDebugGeography(geography)
        UMP_TEST_DEVICE_IDS.forEach { debug.addTestDeviceHashedId(it) }
        return builder.setConsentDebugSettings(debug.build()).build()
    }

    /** Re-opens the consent choices (pause menu → "Ad privacy settings"). */
    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "privacy options: ${error.message}")
            if (consentInformation.canRequestAds()) startSdk()
        }
    }

    private fun updatePrivacyOptions() {
        privacyOptionsRequired = consentInformation.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun startSdk() {
        if (sdkInitialized) return
        sdkInitialized = true
        MobileAds.initialize(appContext) {
            loadInterstitial()
            loadRewarded()
        }
    }

    /** Compose-observable so the game-over UI can reactively show/hide the continue option. */
    var isRewardedReady by mutableStateOf(false)
        private set

    private fun loadInterstitial() {
        InterstitialAd.load(
            appContext,
            interstitialUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "interstitial failed to load: ${error.message}")
                    interstitialAd = null
                }
            },
        )
    }

    private fun loadRewarded() {
        RewardedAd.load(
            appContext,
            rewardedUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isRewardedReady = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "rewarded failed to load: ${error.message}")
                    rewardedAd = null
                    isRewardedReady = false
                }
            },
        )
    }

    /** Shows the preloaded interstitial if one's ready; otherwise just calls [onDone] immediately. */
    fun showInterstitial(activity: Activity, onDone: () -> Unit) {
        val ad = interstitialAd
        if (ad == null) {
            onDone()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                loadInterstitial()
                onDone()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                loadInterstitial()
                onDone()
            }
        }
        ad.show(activity)
    }

    /**
     * Shows the preloaded rewarded ad. [onReward] fires only if the player actually watches
     * it through; [onUnavailable] fires if there's no ad ready or they dismiss it early.
     */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            onUnavailable()
            return
        }
        isRewardedReady = false
        var earnedReward = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadRewarded()
                if (!earnedReward) onUnavailable()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                loadRewarded()
                onUnavailable()
            }
        }
        ad.show(
            activity,
            OnUserEarnedRewardListener {
                earnedReward = true
                onReward()
            },
        )
    }
}
