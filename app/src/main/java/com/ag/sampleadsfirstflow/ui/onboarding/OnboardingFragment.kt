package com.ag.sampleadsfirstflow.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import com.ads.control.admob.AppOpenManager
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.native.FirstFlowNativePreloaded
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.base.BaseFragment
import com.ag.sampleadsfirstflow.databinding.FragmentOnboardingBinding
import com.ag.sampleadsfirstflow.flow.FirstFlowNavigator
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.bumptech.glide.Glide
import org.koin.android.ext.android.inject

class OnboardingFragment : BaseFragment<FragmentOnboardingBinding>() {
    companion object {
        private const val ARG_POSITION = "ARG_POSITION"

        fun newInstance(position: Int): OnboardingFragment {
            val fragment = OnboardingFragment()
            fragment.arguments = bundleOf(ARG_POSITION to position)
            return fragment
        }
    }

    private val viewModel: OnboardingViewModel by inject()
    private val position by lazy {
        runCatching { arguments?.getInt(ARG_POSITION) }.getOrNull() ?: 0
    }

    override fun inflateBinding(inflater: LayoutInflater): FragmentOnboardingBinding {
        return FragmentOnboardingBinding.inflate(inflater)
    }

    override fun isDisplayCutout(): Boolean = true

    override fun updateUI(view: View, savedInstanceState: Bundle?) {
        viewModel.trackScreenView(
            isFullScreen = false,
            position = position
        )
        if (resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
            binding.lavSwipe.scaleX = -1f
        } else {
            binding.lavSwipe.scaleX = 1f
        }
        when (position) {
            0 -> {
                Glide.with(getContextF())
                    .load(R.drawable.img_onboarding_1)
                    .into(binding.imgOnbBackground)
                if (!viewModel.isPreloadNativeFull && IsSkipControl.isSkip()) {
                    viewModel.isPreloadNativeFull = true
                    activity?.let {
                        NativePlacement.ONBOARDING_FULL_1.preloadAd(context = it)
                        NativePlacement.ONBOARDING_FULL_2.preloadAd(context = it)
                    }
                }
            }

            1 -> {
                Glide.with(getContextF())
                    .load(R.drawable.img_onboarding_2)
                    .into(binding.imgOnbBackground)
            }

            2 -> {
                Glide.with(getContextF())
                    .load(R.drawable.img_onboarding_3)
                    .into(binding.imgOnbBackground)

            }

            else -> {
                Glide.with(getContextF())
                    .load(R.drawable.img_onboarding_4)
                    .into(binding.imgOnbBackground)
                activity?.let {
                    InterstitialAdManager.loadInterOnboarding(it)
                }
                // Welcome can be skipped by its reopen flag; then home follows and needs no preload.
                if (!viewModel.isPreloadNativeFeature) {
                    viewModel.isPreloadNativeFeature = true
                    activity?.let {
                        FirstFlowNativePreloaded.preloadForStep(
                            it,
                            FirstFlowNavigator.stepAfterOnboarding(),
                        )
                    }
                }
            }
        }

        binding.lavSwipe.isVisible = position == 1
        binding.tvSwipe.isVisible = position == 1
    }

    override fun onResume() {
        super.onResume()
        (activity as? OnboardingActivity)?.isInOnboardingFull = false
        if (remoteAds.appOpenAdConfig.enable && remoteAds.appOpenAdConfig.listAds.count { it.enableAd } > 0) AppOpenManager.getInstance().enableAppResume()
    }
}
