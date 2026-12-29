package com.ag.sampleadsfirstflow.ads.reward

import android.app.Activity
import com.ads.control.ads.AzAdCallback
import com.ads.control.ads.AzAds
import com.ads.control.ads.forceShowRewardAd
import com.ads.control.ads.loadRewardAdList
import com.ads.control.ads.wrapper.ApAdError
import com.ads.control.ads.wrapper.ApRewardAd
import com.ads.control.ads.wrapper.ApRewardItem
import com.ads.control.billing.AppPurchase
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.utils.network.isInternetAvailable

class RewardAdsWrapper(
    private val config: RewardPlacement,
) {
    private var isRequestAds = false
    private var rewardAd: ApRewardAd? = null
    private var onUserEarn: Boolean = false

    private fun isAdsReady(): Boolean {
        return rewardAd?.isReady() == true
    }

    fun preload(activity: Activity) {
        if (!isRequestAds
            && !isAdsReady()
            && activity.isInternetAvailable()
            && config.canShowAds()
            && !AppPurchase.getInstance().isPurchased()
        ) {
            isRequestAds = true
            AzAds.getInstance().loadRewardAdList(
                activity,
                config.listId(),
                object : AzAdCallback() {
                    override fun onRewardAdLoaded(apRewardAd: ApRewardAd) {
                        super.onRewardAdLoaded(apRewardAd)
                        rewardAd = apRewardAd
                        isRequestAds = false
                    }

                    override fun onAdFailedToLoad(adError: ApAdError?) {
                        super.onAdFailedToLoad(adError)
                        isRequestAds = false
                    }
                }
            )
        }
    }

    fun showAd(
        activity: Activity,
        onNextAction: () -> Unit = {},
        onAdNotReady: () -> Unit = {},
    ) {
        if (isAdsReady()) {
            AzAds.getInstance().forceShowRewardAd(
                activity,
                rewardAd!!,
                object : AzAdCallback() {
                    override fun onNextAction() {
                        super.onNextAction()
                        rewardAd = null
                        if (onUserEarn) {
                            onNextAction()
                        }
                        onUserEarn = false
                    }

                    override fun onUserEarnedReward(rewardItem: ApRewardItem) {
                        super.onUserEarnedReward(rewardItem)
                        onUserEarn = true
                    }

                    override fun onAdFailedToShow(adError: ApAdError?) {
                        super.onAdFailedToShow(adError)
                        onNextAction()
                    }
                }
            )
        } else {
            if (config.canShowAds()) {
                onAdNotReady()
            } else {
                onNextAction()
            }
        }
    }
}

enum class RewardPlacement(
    val listId: () -> List<String>,
    val canShowAds: () -> Boolean,
) {
    REWARD_ALL(
        listId = {
            remoteAds.adRewardAllConfig.listAds.filter { it.enableAd }.map { it.adUnit }
        },
        canShowAds = { remoteAds.adRewardAllConfig.enable },
    )
}