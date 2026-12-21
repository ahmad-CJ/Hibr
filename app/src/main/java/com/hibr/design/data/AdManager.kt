package com.hibr.design.data

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.hibr.design.Config
import java.util.concurrent.atomic.AtomicBoolean

/**
 * الإعلانات: موافقة المستخدم (UMP) ثم تهيئة AdMob.
 *  - مكافأة: لفتح تصدير Full HD مرة واحدة.
 *  - بيني: مرة واحدة بعد تصدير ناجح، مع حدّ زمني.
 *  - أصلي: بطاقة داخل قائمة القوالب.
 * نسخ debug تستخدم معرّفات الاختبار الرسمية من Google حتى لا تُحتسب نقراتك على حسابك.
 */
object AdManager {
    private val initialized = AtomicBoolean(false)
    private lateinit var appContext: Context
    private var debug = false

    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false
    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var lastInterstitialAt = 0L
    private var lastRewardAt = 0L

    private const val INTERSTITIAL_GAP_MS = 3 * 60_000L
    private const val AFTER_REWARD_GAP_MS = 10 * 60_000L

    private fun rewardedId() = if (debug) Config.TEST_REWARDED else Config.ADMOB_REWARDED
    private fun interstitialId() = if (debug) Config.TEST_INTERSTITIAL else Config.ADMOB_INTERSTITIAL
    private fun nativeId() = if (debug) Config.TEST_NATIVE else Config.ADMOB_NATIVE

    /** الإعلانات تعمل فقط لغير المشتركين. */
    val adsEnabled: Boolean get() = !BillingManager.isPremium

    fun isOnline(ctx: Context): Boolean {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** يُستدعى من MainActivity.onCreate. */
    fun start(activity: Activity) {
        appContext = activity.applicationContext
        debug = Entitlements.isDebug(appContext)
        val ci = UserMessagingPlatform.getConsentInformation(activity)
        ci.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    if (ci.canRequestAds()) initAds()
                }
            },
            { if (ci.canRequestAds()) initAds() },
        )
        if (ci.canRequestAds()) initAds()
    }

    private fun initAds() {
        if (!initialized.compareAndSet(false, true)) return
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                .build()
        )
        MobileAds.initialize(appContext) {
            preloadRewarded()
            preloadInterstitial()
        }
    }

    val canRequestAds: Boolean
        get() = initialized.get()

    /** حالة الإعلانات للتشخيص (تظهر في الإعدادات بنسخ debug). */
    fun status(): String =
        "init=${initialized.get()} rewarded=${rewarded != null} interstitial=${interstitial != null} premium=${BillingManager.isPremium} testIds=$debug"

    fun privacyOptionsRequired(activity: Activity): Boolean =
        UserMessagingPlatform.getConsentInformation(activity).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
    }

    // ---------------------------------------------------------------- مكافأة
    private fun preloadRewarded() {
        if (!adsEnabled || rewarded != null || rewardedLoading || !initialized.get()) return
        rewardedLoading = true
        RewardedAd.load(appContext, rewardedId(), AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewarded = ad
                rewardedLoading = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                rewarded = null
                rewardedLoading = false
            }
        })
    }

    /** هل يمكن الآن عرض إعلان مكافأة؟ */
    fun rewardedReady(): Boolean = rewarded != null

    /** يعرض إعلان المكافأة. onEarned عند استحقاق المكافأة، وonFail إن لم يتوفّر إعلان. */
    fun showRewarded(activity: Activity, onEarned: () -> Unit, onFail: () -> Unit) {
        val ad = rewarded
        if (ad == null) {
            preloadRewarded()
            onFail()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                preloadRewarded()
                if (earned) onEarned()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                preloadRewarded()
                onFail()
            }
        }
        ad.show(activity) {
            earned = true
            lastRewardAt = SystemClock.elapsedRealtime()
        }
    }

    // ---------------------------------------------------------------- بيني
    private fun preloadInterstitial() {
        if (!adsEnabled || interstitial != null || interstitialLoading || !initialized.get()) return
        interstitialLoading = true
        InterstitialAd.load(appContext, interstitialId(), AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitial = ad
                interstitialLoading = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitial = null
                interstitialLoading = false
            }
        })
    }

    /** بعد تصدير ناجح فقط: مرة كل 3 دقائق كحد أقصى، ولا يظهر بعد إعلان مكافأة مباشرة. */
    fun maybeShowInterstitial(activity: Activity) {
        if (!adsEnabled) return
        val now = SystemClock.elapsedRealtime()
        if (lastInterstitialAt != 0L && now - lastInterstitialAt < INTERSTITIAL_GAP_MS) return
        if (lastRewardAt != 0L && now - lastRewardAt < AFTER_REWARD_GAP_MS) return
        val ad = interstitial
        if (ad == null) {
            preloadInterstitial()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                preloadInterstitial()
            }
        }
        lastInterstitialAt = now
        ad.show(activity)
    }

    // ---------------------------------------------------------------- أصلي
    fun loadNative(ctx: Context, onLoaded: (NativeAd) -> Unit) {
        if (!adsEnabled || !initialized.get()) return
        val loader = AdLoader.Builder(ctx, nativeId())
            .forNativeAd { ad -> onLoaded(ad) }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {}
            })
            .build()
        loader.loadAd(AdRequest.Builder().build())
    }
}
