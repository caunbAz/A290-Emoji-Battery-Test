package com.ag.sampleadsfirstflow.ads.splash

import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.DefaultLifecycleObserver
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement

import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.visible
import com.facebook.shimmer.ShimmerFrameLayout

interface AdSplashCompleteListener {
    fun onAdComplete(adName: String)
}

class NativeSplashManager(
    private val activity: AppCompatActivity,
    private val adContainer: FrameLayout,
    private val shimmerView: ShimmerFrameLayout,
    private val listener: AdSplashCompleteListener,
) : DefaultLifecycleObserver {
    companion object {
        const val TAG = "NativeSplashManager"
    }

    private var isCleanedUp = false
    private var isCallAdComplete = false

    init {
        activity.lifecycle.addObserver(this)
    }

    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = activity,
            config = NativePlacement.SPLASH,
            lifecycleOwner = activity,
            adContainer = { adContainer },
            shimmerView = { shimmerView },
        )
    }

    fun loadNative() {
        if (remoteAds.adNativeSplashConfig.enable) {
            adContainer.visible()
            nativeAdsWrapper.apply {
                setupNativeAd(TAG)
                registerAdCallbacks(
                    onImpression = {
                        if (isCleanedUp) return@registerAdCallbacks
                        onAdComplete()
                    },
                    onFailed = {
                        if (isCleanedUp) return@registerAdCallbacks
                        onAdComplete()
                    },
                )
                requestAds()
            }
        } else {
            adContainer.gone()
            onAdComplete()
        }
    }

    fun cleanup() {
        isCleanedUp = true
        activity.lifecycle.removeObserver(this)
    }

    private fun onAdComplete() {
        if (isCallAdComplete) return
        isCallAdComplete = true
        listener.onAdComplete(TAG)
    }
}