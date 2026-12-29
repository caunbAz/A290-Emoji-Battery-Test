package com.ag.sampleadsfirstflow.ads.native

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.ads.control.admob.AppOpenManager
import com.ads.control.billing.AppPurchase
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityNativeSplashBinding
import com.ag.sampleadsfirstflow.remoteconfig.model.native_full.NativeFullConfig
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.network.isInternetAvailable
import com.ag.sampleadsfirstflow.utils.extensions.visible
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Native full-screen ad shown immediately after an Interstitial closes, before the caller's
 * `onDone` navigation actually runs (part of the "auto-skip interstitial" flow).
 */
class NativeAfterInterActivity : BaseActivity<ActivityNativeSplashBinding>() {

    companion object {
        private const val EXTRA_PLACEMENT = "extra_placement"

        private var pendingOnDone: (() -> Unit)? = null
        private var activeActivity: java.lang.ref.WeakReference<NativeAfterInterActivity>? = null

        private fun fullConfig(placement: NativePlacement): NativeFullConfig = when (placement) {
            NativePlacement.FULL_AFTER_INTER_SPLASH -> remoteLogic.fullAfterInterSplashConfig
            NativePlacement.FULL_AFTER_INTER_HOME -> remoteLogic.fullAfterInterHomeConfig
            else -> remoteLogic.fullAfterLanguageConfig
        }

        private fun isEnabled(placement: NativePlacement): Boolean = when (placement) {
            NativePlacement.FULL_AFTER_INTER_SPLASH -> remoteAds.adNativeFullAfterInterSplashConfig.enable
            NativePlacement.FULL_AFTER_INTER_HOME -> remoteAds.adNativeFullAfterInterHomeConfig.enable
            NativePlacement.FULL_AFTER_LANGUAGE -> remoteAds.adNativeFullAfterLanguageConfig.enable
            else -> false
        }

        /**
         * Shows the native full-screen ad for [placement] over [activity], then calls [onDone].
         * No-ops straight to [onDone] when the ad can't/shouldn't show, and when one instance of
         * this Activity is already showing (re-entrancy guard).
         */
        fun start(activity: Activity?, placement: NativePlacement, onDone: () -> Unit) {
            val canShow = activity != null &&
                    !activity.isFinishing &&
                    !activity.isDestroyed &&
                    isEnabled(placement) &&
                    activity.isInternetAvailable() &&
                    !AppPurchase.getInstance().isPurchased()

            if (!canShow) {
                onDone()
                return
            }
            val alreadyShowing = synchronized(this) {
                activeActivity?.get()?.takeUnless {
                    it.isFinishing || it.isDestroyed
                } != null
            }
            if (alreadyShowing) {
                onDone()
                return
            }
            if (!IsSkipControl.isSkip()) {
                onDone()
                return
            }
            synchronized(this) {
                pendingOnDone = onDone
            }
            runCatching {
                activity.startActivity(
                    Intent(activity, NativeAfterInterActivity::class.java)
                        .putExtra(EXTRA_PLACEMENT, placement.name)
                )
            }.onFailure {
                synchronized(this) { pendingOnDone = null }
                onDone()
            }
        }
    }

    override val observeNoInternet = false

    private var isFinished = false
    private var isAdImpression = false
    private var hasStartedTimers = false
    private var skipJob: Job? = null
    private var nativeAdsWrapper: NativeAdsWrapper? = null

    private val placement by lazy {
        runCatching {
            NativePlacement.valueOf(intent.getStringExtra(EXTRA_PLACEMENT).orEmpty())
        }.getOrDefault(NativePlacement.FULL_AFTER_INTER_SPLASH)
    }

    private val nativeFullConfig by lazy { fullConfig(placement) }

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityNativeSplashBinding =
        ActivityNativeSplashBinding.inflate(layoutInflater)

    override fun isDisplayCutout(): Boolean = true

    override fun updateUI(savedInstanceState: Bundle?) {
        val onDone = synchronized(NativeAfterInterActivity::class.java) { pendingOnDone }
        if (onDone == null) {
            finish()
            return
        }
        synchronized(NativeAfterInterActivity::class.java) {
            activeActivity = java.lang.ref.WeakReference(this)
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
            }
        })
        nativeAdsWrapper = NativeAdsWrapper(
            activity = this,
            config = placement,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAd },
            shimmerView = { binding.shimmerNativeAd.shimmerContainerNative },
        ).apply {
            setupNativeAd("native_after_inter_${placement.name.lowercase()}")
            registerAdCallbacks(
                onImpression = {
                    isAdImpression = true
                    initListener()
                },
                onFailed = { if (!isAdImpression) finishAndContinue() },
            )
            requestAds()
        }
        binding.rlLoading.gone()
        binding.flNativeAd.visible()
        initListener()
    }

    override fun onResume() {
        super.onResume()
        AppOpenManager.getInstance().disableAppResume()
    }

    private fun initListener() {
        runCatching {
            binding.flNativeAd.findViewById<View>(R.id.btnNext)?.let {
                it.setOnClickListener {
                    finishAndContinue()
                }
            }
            val btnSkip = binding.flNativeAd.findViewById<View?>(R.id.tvSkip)
            btnSkip?.postDelayed({
                btnSkip.isVisible = nativeFullConfig.isShowClose
            }, nativeFullConfig.delayShowClose)
            btnSkip?.let {
                it.setOnClickListener {
                    finishAndContinue()
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || hasStartedTimers || pendingOnDone == null) return
        hasStartedTimers = true
        countDownSkip()
    }

    private fun countDownSkip() {
        skipJob?.cancel()
        skipJob = lifecycleScope.launch {
            delay(nativeFullConfig.timeDelaySkip.milliseconds)
            if (isActive) finishAndContinue()
        }
    }

    private fun finishAndContinue() {
        if (isFinished) return
        isFinished = true
        skipJob?.cancel()
        val onDone = synchronized(NativeAfterInterActivity::class.java) {
            pendingOnDone.also { pendingOnDone = null }
        }
        onDone?.invoke()
        finish()
    }

    override fun onDestroy() {
        synchronized(NativeAfterInterActivity::class.java) {
            if (activeActivity?.get() === this) activeActivity = null
        }
        nativeAdsWrapper = null
        super.onDestroy()
        if (remoteAds.appOpenAdConfig.enable) {
            AppOpenManager.getInstance().enableAppResume()
        }
    }
}
