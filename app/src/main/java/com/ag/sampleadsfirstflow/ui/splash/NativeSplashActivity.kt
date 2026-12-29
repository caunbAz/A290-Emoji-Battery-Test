package com.ag.sampleadsfirstflow.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.control.ads.AzAdCallback
import com.ads.control.ads.wrapper.ApAdError
import com.ads.control.helper.adnative.NativeAdConfig
import com.ads.control.helper.adnative.NativeAdHelper
import com.ads.control.helper.adnative.params.AdNativeMediation
import com.ads.control.helper.adnative.params.NativeAdParam
import com.ads.control.helper.adnative.params.NativeLayoutMediation
import com.ag.sampleadsfirstflow.R

import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityNativeSplashBinding
import com.ag.sampleadsfirstflow.flow.FirstFlowNavigator
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.remoteconfig.model.splash.SplashConfig
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.ui.home.MainActivity
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.visible
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("CustomSplashScreen")
class NativeSplashActivity : BaseActivity<ActivityNativeSplashBinding>() {
    companion object {
        var nativeAdSplash: SplashConfig? = null
    }

    override val observeNoInternet = false

    private var job: Job? = null
    private var jobLoading: Job? = null
    private var isFinishLoading = false

    /** Set from an SDK callback thread. */
    @Volatile
    private var isAdImpression = false

    private val nativeAdHelper by lazy {
        nativeAdSplash?.let {
            nativeAdProvider(
                adUnit = it.adUnit,
                isShowAd = remoteAds.isAdsEnable,
                layout = R.layout.layout_native_full_screen_onb,
                layoutMeta = if (remoteAds.metaCtrLow) R.layout.layout_native_full_screen_meta_low else R.layout.layout_native_full_screen_meta_high,
            )
        }
    }

    override fun isDisplayCutout(): Boolean = true

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityNativeSplashBinding {
        return ActivityNativeSplashBinding.inflate(layoutInflater)
    }

    override fun updateUI(savedInstanceState: Bundle?) {
        countDownLoading()
    }

    private fun loadAds() {
        nativeAdHelper
            ?.setNativeContentView(binding.flNativeAd)
            ?.setShimmerLayoutView(binding.shimmerNativeAd.shimmerContainerNative)
        nativeAdHelper?.requestAds(NativeAdParam.Request.create())
        nativeAdHelper?.registerAdListener(object : AzAdCallback() {
            override fun onAdImpression() {
                super.onAdImpression()
                isAdImpression = true
                if (!IsSkipControl.isSkip()) job?.cancel()
                initListener()
            }

            override fun onAdFailedToLoad(adError: ApAdError?) {
                super.onAdFailedToLoad(adError)
                navigateToNextScreen()
            }

            override fun onAdClicked() {
                super.onAdClicked()
            }
        })
        initListener()
    }

    private fun initListener() {
        runCatching {
            binding.flNativeAd.findViewById<View>(R.id.btnNext)?.let {
                it.setOnClickListener {
                    navigateToNextScreen()
                }
            }
            val btnSkip = binding.flNativeAd.findViewById<View>(R.id.tvSkip)
            btnSkip.postDelayed({
                // Without auto-next the skip button is the way out, so it always shows.
                btnSkip.isVisible =
                    remoteLogic.nativeFullSplashConfig.isShowClose || !IsSkipControl.isSkip()
            }, remoteLogic.nativeFullSplashConfig.delayShowClose)
            btnSkip?.let {
                it.setOnClickListener {
                    navigateToNextScreen()
                }
            }
        }
    }

    private fun navigateToNextScreen() {
        if (!preferenceHelper.isFinishFirstFlow) {
            FirstFlowNavigator.navigate(this@NativeSplashActivity, FirstFlowNavigator.stepAfterSplash(), true)
        } else {
            startActivity(Intent(this, MainActivity::class.java))
        }
        finish()
    }

    override fun onResume() {
        super.onResume()
        countDownSkip()
    }

    /**
     * Auto-next over a shown ad only runs when isSkip(). Until an ad is on screen it always runs, so
     * the screen can never get stuck without a button.
     */
    private fun countDownSkip() {
        job?.cancel()
        if (isAdImpression && !IsSkipControl.isSkip()) return
        val remoteDelay = remoteLogic.nativeFullSplashConfig.timeDelaySkip
        val delayTime = if (isFinishLoading) {
            (remoteDelay - 1_000).coerceAtLeast(0L)
        } else {
            remoteDelay
        }
        job = lifecycleScope.launch {
            delay(delayTime.milliseconds)
            if (isActive) {
                navigateToNextScreen()
            }
        }
    }

    private fun countDownLoading() {
        isFinishLoading = false
        jobLoading?.cancel()
        jobLoading = lifecycleScope.launch {
            delay(1_000)
            if (isActive) {
                isFinishLoading = true
                binding.rlLoading.gone()
                binding.flNativeAd.visible()
                loadAds()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        job?.cancel()
    }
}

fun AppCompatActivity.nativeAdProvider(
    adUnit: String,
    isShowAd: Boolean,
    @LayoutRes layout: Int,
    lifecycleOwner: LifecycleOwner? = null,
    @LayoutRes layoutMeta: Int? = null,
): NativeAdHelper {
    val config = NativeAdConfig(
        adUnit,
        isShowAd,
        true,
        layout,
        "native_splash_screen",
    )
    layoutMeta?.let {
        config.setLayoutMediation(
            NativeLayoutMediation(
                AdNativeMediation.FACEBOOK, it
            )
        )
    }
    return NativeAdHelper(
        this,
        lifecycleOwner ?: this,
        config
    )
}