package com.example.game

import android.app.Application
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.adivery.sdk.Adivery
import com.adivery.sdk.AdiveryListener
import com.example.BuildConfig

/**
 * Manages a real Adivery interstitial ad (for Myket / Bazaar distribution)
 * shown at most ONCE per calendar day right before the player enters gameplay.
 *
 * Keys are injected via the Secrets Gradle Plugin (.env / AI Studio Secrets panel)
 * through BuildConfig. If keys are not yet configured, offline, or unfilled,
 * gameplay proceeds immediately without showing any fake ad UI.
 */
class DailyAdManager(
    private val application: Application,
    private val onAdOpened: () -> Unit,
    private val onAdClosed: () -> Unit
) {
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val appId: String = BuildConfig.ADIVERY_APP_ID.trim()
    private val placementId: String = BuildConfig.ADIVERY_INTERSTITIAL_PLACEMENT_ID.trim()

    private val isConfigured: Boolean =
        isRealKey(appId) && isRealKey(placementId)

    private var pendingAction: (() -> Unit)? = null
    private var showingAd: Boolean = false
    private var adOpenedThisAttempt: Boolean = false
    private var released: Boolean = false

    private val openTimeoutRunnable = Runnable {
        if (!adOpenedThisAttempt && pendingAction != null) {
            Log.w(TAG, "Adivery ad did not open in time; proceeding to game")
            showingAd = false
            onAdClosed()
            flushPendingAction()
        }
    }

    private val adListener = object : AdiveryListener() {
        override fun onInterstitialAdLoaded(placementId: String) {
            if (placementId != this@DailyAdManager.placementId) return
            Log.d(TAG, "Daily interstitial ad loaded")
        }

        override fun onInterstitialAdShown(placementId: String) {
            if (placementId != this@DailyAdManager.placementId) return
            adOpenedThisAttempt = true
            mainHandler.removeCallbacks(openTimeoutRunnable)
            // Mark shown immediately so the ad plays at most once per calendar day
            markShownToday()
            showingAd = true
            mainHandler.post { onAdOpened() }
        }

        override fun onInterstitialAdClosed(placementId: String) {
            if (placementId != this@DailyAdManager.placementId) return
            mainHandler.removeCallbacks(openTimeoutRunnable)
            showingAd = false
            adOpenedThisAttempt = false
            mainHandler.post {
                onAdClosed()
                flushPendingAction()
            }
        }
    }

    init {
        if (isConfigured) {
            try {
                Adivery.configure(application, appId)
                Adivery.addGlobalListener(adListener)
                preloadIfNeeded()
            } catch (t: Throwable) {
                Log.w(TAG, "Adivery init failed", t)
            }
        }
    }

    private fun isRealKey(value: String): Boolean =
        value.isNotEmpty() && !value.startsWith("MY_") && !value.startsWith("YOUR_")

    fun hasShownToday(today: Int = DailyAndEndlessGenerator.todayDateInt()): Boolean =
        prefs.getInt(KEY_LAST_AD_DATE, 0) == today

    private fun markShownToday(today: Int = DailyAndEndlessGenerator.todayDateInt()) {
        prefs.edit().putInt(KEY_LAST_AD_DATE, today).apply()
    }

    fun preloadIfNeeded() {
        if (!isConfigured || released || hasShownToday()) return
        try {
            if (!Adivery.isLoaded(placementId)) {
                Adivery.prepareInterstitialAd(application, placementId)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Adivery preload failed", t)
        }
    }

    /**
     * Runs [onReady] after showing today's single interstitial ad if eligible and loaded.
     * If today's ad was already shown, keys are missing, or no ad is ready, runs immediately.
     */
    fun runWithDailyAdGate(onReady: () -> Unit) {
        if (!isConfigured || released || hasShownToday() || showingAd) {
            onReady()
            return
        }
        val ready = try {
            Adivery.isLoaded(placementId)
        } catch (t: Throwable) {
            Log.w(TAG, "Adivery isLoaded failed", t)
            false
        }
        if (!ready) {
            preloadIfNeeded()
            onReady()
            return
        }
        adOpenedThisAttempt = false
        pendingAction = onReady
        mainHandler.removeCallbacks(openTimeoutRunnable)
        mainHandler.postDelayed(openTimeoutRunnable, SHOW_OPEN_TIMEOUT_MS)
        try {
            Adivery.showAd(placementId)
        } catch (t: Throwable) {
            Log.w(TAG, "Adivery showAd failed", t)
            mainHandler.removeCallbacks(openTimeoutRunnable)
            flushPendingAction()
        }
    }

    private fun flushPendingAction() {
        val action = pendingAction
        pendingAction = null
        action?.invoke()
    }

    fun release() {
        released = true
        mainHandler.removeCallbacks(openTimeoutRunnable)
        pendingAction = null
        if (isConfigured) {
            try {
                Adivery.removeGlobalListener(adListener)
            } catch (_: Throwable) {
            }
        }
    }

    private companion object {
        const val TAG = "DailyAdManager"
        const val PREFS_NAME = "neon_jump_ads"
        const val KEY_LAST_AD_DATE = "last_daily_ad_date"
        const val SHOW_OPEN_TIMEOUT_MS = 1500L
    }
}
