package com.ag.sampleadsfirstflow.ui.language

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import androidx.lifecycle.lifecycleScope
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativeAfterInterActivity
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityLanguageNextBinding
import com.ag.sampleadsfirstflow.flow.FirstFlowNavigator
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.utils.Language
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.parcelable
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** "Applying selected language" screen, shared by every language-picker flow (default/flow2/flow3). */
class LanguageNextActivity : BaseActivity<ActivityLanguageNextBinding>() {
    companion object {
        const val ITEM_LANGUAGE = "item_language"

        /** Auto-next dwell shared by both applying screens (language 4 and language 5). */
        const val AUTO_NEXT_DELAY_MS = 1500L
    }

    private val itemLanguage by lazy {
        runCatching {
            intent.extras?.parcelable<LanguageItem>(ITEM_LANGUAGE)
        }.getOrNull() ?: LanguageItem(
            flagId = R.drawable.ic_flag_uk,
            name = "English",
            code = "en"
        )
    }
    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_NEXT,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAd },
            shimmerView = { binding.shimmerAd.shimmerContainerNative }
        )
    }
    private val nativeAdsWrapperSmall by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_SMALL,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAdSmall },
            shimmerView = { binding.shimmerAdSmall.shimmerContainerNative }
        )
    }


    private var job: Job? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (preferenceHelper.isUfo()) {
            Analytics.track("ufo_language_next")
        }
    }

    override fun updateUI(savedInstanceState: Bundle?) {
        itemLanguage.let {
            binding.imgItemFlag.setImageResource(if (it.isSystemDefault) R.drawable.ic_system_default else it.flagId)
            binding.tvItemName.text =
                if (it.isSystemDefault) getString(R.string.system_default_language) else it.name
        }

        countDownSkip()
        binding.buttonDone.setOnClickListener {
            job?.cancel()
            Language.changeLanguage(this, itemLanguage.code)
            NativeAfterInterActivity.start(this, NativePlacement.FULL_AFTER_LANGUAGE) {
                navigateToNextScreen()
            }
        }
    }

    /** Any tap on the screen extends the auto-navigate countdown. */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) {
            countDownSkip()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun loadAd() {
        super.loadAd()
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_next")
            requestAds()
        }
        with(nativeAdsWrapperSmall){
            setupNativeAd("native_language_small")
            requestAds(true)
        }
    }
    private fun cleanUp() {
        job?.cancel()
        job = null
    }

    override fun onDestroy() {
        cleanUp()
        super.onDestroy()
    }

    /** Auto-next only runs when isSkip(); otherwise the user moves on with buttonDone. */
    private fun countDownSkip() {
        job?.cancel()
        if (!IsSkipControl.isSkip()) return
        job = lifecycleScope.launch {
            delayWhileOnline(AUTO_NEXT_DELAY_MS)
            if (isActive) {
                Language.changeLanguage(this@LanguageNextActivity, itemLanguage.code)
                NativeAfterInterActivity.start(this@LanguageNextActivity, NativePlacement.FULL_AFTER_LANGUAGE) {
                    navigateToNextScreen()
                }
            }
        }
    }

    private fun navigateToNextScreen() {
        job?.cancel()
        FirstFlowNavigator.navigate(this, FirstFlowNavigator.stepAfterLanguage())
        finish()
    }

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityLanguageNextBinding =
        ActivityLanguageNextBinding.inflate(layoutInflater)
}
