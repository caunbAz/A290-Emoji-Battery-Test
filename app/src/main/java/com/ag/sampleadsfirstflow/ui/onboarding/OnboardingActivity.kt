package com.ag.sampleadsfirstflow.ui.onboarding

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.ads.control.billing.AppPurchase
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ads.OnboardingNativeConfig
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement

import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityOnboardingBinding
import com.ag.sampleadsfirstflow.flow.FirstFlowNavigator
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.utils.network.isInternetAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class OnboardingActivity : BaseActivity<ActivityOnboardingBinding>(){
    companion object {
        var userAction = UserAction.NEXT
    }

    private var jobNextPage: Job? = null
    var isInOnboardingFull = false

    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.ONBOARDING,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAd },
            shimmerView = { binding.shimmerAd.shimmerContainerNative }
        )
    }

    private val listFragment by lazy {
        mutableListOf<OnboardingPage>().apply {
            add(
                OnboardingPage(
                    fragment = OnboardingFragment.newInstance(0),
                    showTabLayout = true,
                    shouldShowAd = ::isShowNativeOnb1,
                )
            )
            add(
                OnboardingPage(
                    fragment = OnboardingFragment.newInstance(1),
                    showTabLayout = true,
                    shouldShowAd = ::isShowNativeOnb2
                )
            )
            if (isShowNativeFullScreen1()) {
                add(
                    OnboardingPage(
                        fragment = OnboardingFullFragment.newInstance(0),
                        showTabLayout = false,
                        shouldShowAd = { false }
                    )
                )
            }
            add(
                OnboardingPage(
                    fragment = OnboardingFragment.newInstance(2),
                    showTabLayout = true,
                    shouldShowAd = ::isShowNativeOnb3
                )
            )
            if (isShowNativeFullScreen2()) {
                add(
                    OnboardingPage(
                        fragment = OnboardingFullFragment.newInstance(1),
                        showTabLayout = false,
                        shouldShowAd = { false }
                    )
                )
            }
            add(
                OnboardingPage(
                    fragment = OnboardingFragment.newInstance(3),
                    showTabLayout = true,
                    shouldShowAd = ::isShowNativeOnb4
                )
            )
        }
    }

    private val adapter by lazy {
        OnboardingViewPagerAdapter(this, listFragment.map { it.fragment })
    }
    private var previousPosition = 0

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityOnboardingBinding {
        return ActivityOnboardingBinding.inflate(layoutInflater)
    }

    override fun isDisplayCutout(): Boolean = true

    override fun updateUI(savedInstanceState: Bundle?) {
        binding.tvNext.setOnClickListener { nextPage() }
        binding.viewPager.adapter = adapter
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                userAction = if (position > previousPosition) {
                    UserAction.NEXT
                } else {
                    UserAction.BACK
                }
                previousPosition = position
                super.onPageSelected(position)
                updateTextNext()
                setActiveIndicator()
                lifecycleScope.launch(Dispatchers.Main) {
                    checkLoadAds()
                }
            }
        })
        binding.indicatorView.setIndicatorMaxCount(listFragment.count { it.fragment is OnboardingFragment })
    }

    private fun updateTextNext() {
        if (getCurrentItem() >= listFragment.size - 1) {
            binding.tvNext.text = getString(R.string.get_started)
        } else {
            binding.tvNext.text = getString(R.string.next)
        }
    }

    private fun setActiveIndicator() {
        val currentItem = getCurrentItem()
        val currentFragment = listFragment.getOrNull(currentItem)
        if (currentFragment?.fragment !is OnboardingFragment) return

        val indicatorIndex = listFragment
            .take(currentItem + 1)
            .count { it.fragment is OnboardingFragment } - 1

        binding.indicatorView.setIndicatorActive(indicatorIndex)
        when (indicatorIndex) {
            0 -> {
                binding.tvTitle.text = getString(R.string.title_onboarding_1)
            }

            1 -> {
                binding.tvTitle.text = getString(R.string.title_onboarding_2)
            }

            2 -> {
                binding.tvTitle.text = getString(R.string.title_onboarding_3)
            }

            else -> {
                binding.tvTitle.text = getString(R.string.title_onboarding_4)
            }
        }
    }

    private fun getCurrentItem(): Int {
        return binding.viewPager.currentItem
    }

    fun nextPage() {
        if (getCurrentItem() >= listFragment.size - 1) {
            InterstitialAdManager.showInterOnboarding(this, isWaiting = true) {
                FirstFlowNavigator.navigate(this, FirstFlowNavigator.stepAfterOnboarding(), clearTask = false)
                finish()
            }
        } else {
            binding.viewPager.setCurrentItem(getCurrentItem() + 1, false)
        }
    }

    fun previousPage() {
        if (getCurrentItem() == 0) {
            finish()
        } else {
            binding.viewPager.setCurrentItem(getCurrentItem() - 1, false)
        }
    }

    fun handleNextPageForOnboardingFull() {
        jobNextPage?.cancel()
        if (isInOnboardingFull.not()) return
        jobNextPage = lifecycleScope.launch {
            delayWhileOnline(100)
            if (userAction == UserAction.NEXT) {
                nextPage()
            } else {
                previousPage()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        handleBackPress()
    }

    private fun handleBackPress() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                previousPage()
            }
        })
    }

    override fun loadAd() {
        super.loadAd()
        nativeAdsWrapper.setupNativeAd("native_onboarding")
    }

    private fun checkLoadAds() {
        val index = getCurrentItem()
        if (index !in listFragment.indices) return
        val currentFragment = listFragment[getCurrentItem()]
        binding.llTabLayout.isVisible = currentFragment.showTabLayout
        binding.tvTitle.isVisible = currentFragment.showTabLayout
        if (currentFragment.shouldShowAd()) {
            requestAds()
        } else {
            cancelAds()
        }
    }

    private fun requestAds() {
        val sizeQueueAfterShow = nativeAdsWrapper.getAvailableAdCount() - 1
        nativeAdsWrapper.requestAdsOnboarding()
        if (sizeQueueAfterShow < 2) {
            nativeAdsWrapper.preloadAd(1)
        }
    }

    private fun cancelAds() {
        nativeAdsWrapper.cancelRequest()
    }

    private fun isShowNativeFullScreen1(): Boolean {
        return remoteAds.adNativeOnboardingFull1Config.enable
                && IsSkipControl.isSkip()
                && isInternetAvailable()
                && !AppPurchase.getInstance().isPurchased()
    }

    private fun isShowNativeFullScreen2(): Boolean {
        return remoteAds.adNativeOnboardingFull2Config.enable
                && IsSkipControl.isSkip()
                && isInternetAvailable()
                && !AppPurchase.getInstance().isPurchased()
    }

    private fun isShowNativeOnb1(): Boolean {
        return OnboardingNativeConfig.screenConfig.isEnableScreen1
    }

    private fun isShowNativeOnb2(): Boolean {
        return OnboardingNativeConfig.screenConfig.isEnableScreen2
    }

    private fun isShowNativeOnb3(): Boolean {
        return OnboardingNativeConfig.screenConfig.isEnableScreen3
    }

    private fun isShowNativeOnb4(): Boolean {
        return OnboardingNativeConfig.screenConfig.isEnableScreen4
    }
}

enum class UserAction {
    BACK, NEXT
}

data class OnboardingPage(
    val fragment: Fragment,
    val showTabLayout: Boolean,
    val shouldShowAd: () -> Boolean,
)
