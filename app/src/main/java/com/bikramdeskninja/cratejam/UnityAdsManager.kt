package com.bikramdeskninja.cratejam

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.example.R
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions

/**
 * Manages live Unity Ads initialization, preloading, and safe display.
 * Live production mode is permanently enabled (testMode = false).
 */
object UnityAdsManager {

    // --- Unity Ads Configuration (LIVE PRODUCTION ADS ONLY) ---
    const val GAME_ID = "800566395"
    const val REWARDED_PLACEMENT_ID = "Rewarded_Android"

    private const val TAG = "UnityAdsManager"

    @Volatile
    private var isInitialized = false

    @Volatile
    private var isInitializing = false

    @Volatile
    private var isRewardedLoaded = false

    @Volatile
    private var isRewardedLoading = false

    private val mainHandler = Handler(Looper.getMainLooper())

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        if (isInitialized || isInitializing) return

        if (GAME_ID.isBlank()) {
            Log.w(TAG, "Unity Ads GAME_ID is blank.")
            return
        }

        if (!UnityAds.isSupported) {
            Log.w(TAG, "Unity Ads is not supported on this device.")
            return
        }

        isInitializing = true
        try {
            UnityAds.initialize(
                appContext,
                GAME_ID,
                false, // Strictly hardcoded live production mode (zero test mode)
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        isInitializing = false
                        isInitialized = true
                        Log.d(TAG, "Unity Ads initialized (live production mode).")
                        preloadRewarded()
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?
                    ) {
                        isInitializing = false
                        isInitialized = false
                        Log.w(TAG, "Unity Ads init failed: $error - $message")
                    }
                }
            )
        } catch (t: Throwable) {
            isInitializing = false
            Log.e(TAG, "Unity Ads init threw exception", t)
        }
    }

    fun isRewardedReady(): Boolean = isInitialized && isRewardedLoaded

    fun preloadRewarded() {
        if (!isInitialized || isRewardedLoading || isRewardedLoaded) return
        isRewardedLoading = true
        try {
            UnityAds.load(
                REWARDED_PLACEMENT_ID,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String?) {
                        isRewardedLoading = false
                        isRewardedLoaded = true
                        Log.d(TAG, "Rewarded ad loaded: $placementId")
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?
                    ) {
                        isRewardedLoading = false
                        isRewardedLoaded = false
                        Log.w(TAG, "Rewarded failed to load: $error - $message")
                    }
                }
            )
        } catch (t: Throwable) {
            isRewardedLoading = false
            Log.e(TAG, "Rewarded load exception", t)
        }
    }

    /**
     * Shows a rewarded ad. Calls [onRewarded] ONLY when the player finishes watching the ad.
     * Always handles offline/unloaded/error states gracefully with a clean Toast.
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewarded: () -> Unit,
        onUnavailableOrDismissed: () -> Unit = {}
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onUnavailableOrDismissed()
            return
        }

        if (!isOnline(activity)) {
            showToast(activity, activity.getString(R.string.ad_unavailable))
            onUnavailableOrDismissed()
            return
        }

        if (!isInitialized) {
            initialize(activity)
            showToast(activity, activity.getString(R.string.ad_unavailable))
            onUnavailableOrDismissed()
            return
        }

        if (!isRewardedLoaded) {
            preloadRewarded()
            showToast(activity, activity.getString(R.string.ad_unavailable))
            onUnavailableOrDismissed()
            return
        }

        isRewardedLoaded = false
        try {
            UnityAds.show(
                activity,
                REWARDED_PLACEMENT_ID,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowFailure(
                        placementId: String?,
                        error: UnityAds.UnityAdsShowError?,
                        message: String?
                    ) {
                        Log.w(TAG, "Rewarded show failed: $error - $message")
                        mainHandler.post {
                            showToast(activity, activity.getString(R.string.ad_unavailable))
                            preloadRewarded()
                            onUnavailableOrDismissed()
                        }
                    }

                    override fun onUnityAdsShowStart(placementId: String?) {
                        Log.d(TAG, "Rewarded started: $placementId")
                    }

                    override fun onUnityAdsShowClick(placementId: String?) {
                        Log.d(TAG, "Rewarded clicked: $placementId")
                    }

                    override fun onUnityAdsShowComplete(
                        placementId: String?,
                        state: UnityAds.UnityAdsShowCompletionState?
                    ) {
                        Log.d(TAG, "Rewarded complete: $state")
                        mainHandler.post {
                            preloadRewarded()
                            if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                onRewarded()
                            } else {
                                onUnavailableOrDismissed()
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Rewarded show exception", t)
            showToast(activity, activity.getString(R.string.ad_unavailable))
            preloadRewarded()
            onUnavailableOrDismissed()
        }
    }

    private fun isOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }

    private fun showToast(context: Context, message: String) {
        mainHandler.post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}
