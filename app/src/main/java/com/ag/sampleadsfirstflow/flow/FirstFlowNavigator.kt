package com.ag.sampleadsfirstflow.flow

import android.content.Context
import android.content.Intent
import com.ads.control.ads.AzAds
import com.ag.sampleadsfirstflow.model.FeatureScreenType
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.ui.feature.FeatureActivity
import com.ag.sampleadsfirstflow.ui.home.MainActivity
import com.ag.sampleadsfirstflow.ui.language.LanguageFlow
import com.ag.sampleadsfirstflow.ui.language.LanguageIntroConfig
import com.ag.sampleadsfirstflow.ui.language.default.LanguageActivity
import com.ag.sampleadsfirstflow.ui.language.default.LanguageScreenType
import com.ag.sampleadsfirstflow.ui.language.flow3.LanguageV3Activity
import com.ag.sampleadsfirstflow.ui.language.flow3.LanguageV3ScreenType
import com.ag.sampleadsfirstflow.ui.language.flow3.listLanguageGroupV3
import com.ag.sampleadsfirstflow.ui.language.flow2.LanguageV2Activity
import com.ag.sampleadsfirstflow.ui.language.flow2.LanguageV2ScreenType
import com.ag.sampleadsfirstflow.ui.onboarding.OnboardingActivity
import com.ag.sampleadsfirstflow.utils.Language
import com.ag.sampleadsfirstflow.utils.PreferenceHelper
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Screens of the first-open flow, in the order they are shown. */
enum class FirstFlowStep {
    LANGUAGE,
    ONBOARDING,
    WELCOME,
    HOME,
}

object FirstFlowNavigator : KoinComponent {
    private val preferenceHelper: PreferenceHelper by inject()

    private val isFirstFlow: Boolean get() = !preferenceHelper.isFinishFirstFlow

    private fun canReopen(isEnabled: Boolean): Boolean =
        isEnabled && AzAds.getInstance().isSkip()

    val shouldShowLanguage: Boolean get() = isFirstFlow || canReopen(remoteLogic.reopenLanguage)

    val shouldShowOnboarding: Boolean get() = isFirstFlow || canReopen(remoteLogic.reopenOnboarding)

    val shouldShowWelcome: Boolean get() = isFirstFlow || canReopen(remoteLogic.reopenWelcome)

    fun stepAfterSplash(): FirstFlowStep = when {
        shouldShowLanguage -> FirstFlowStep.LANGUAGE
        else -> stepAfterLanguage()
    }

    fun stepAfterLanguage(): FirstFlowStep = when {
        shouldShowOnboarding -> FirstFlowStep.ONBOARDING
        else -> stepAfterOnboarding()
    }

    fun stepAfterOnboarding(): FirstFlowStep = when {
        shouldShowWelcome -> FirstFlowStep.WELCOME
        else -> FirstFlowStep.HOME
    }

    fun navigate(context: Context, step: FirstFlowStep, clearTask: Boolean = false) {
        val flags = if (clearTask) {
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        } else {
            0
        }
        when (step) {
            FirstFlowStep.LANGUAGE -> startLanguage(context, flags)
            FirstFlowStep.ONBOARDING -> context.startActivity(
                Intent(context, OnboardingActivity::class.java).addFlags(flags)
            )

            FirstFlowStep.WELCOME ->
                FeatureActivity.start(context, FeatureScreenType.Feature1, flags)

            FirstFlowStep.HOME -> context.startActivity(
                Intent(context, MainActivity::class.java).addFlags(flags)
            )
        }
    }

    private fun startLanguage(context: Context, flags: Int = 0) {
        when (LanguageFlow.getLanguageFlow()) {
            LanguageFlow.Flow2 -> {
                Language.listLanguage.forEach {
                    it.isDefault = false
                    it.isChoose = false
                }
                LanguageV2Activity.start(
                    context,
                    screenType = if (LanguageIntroConfig.isDownloadingEnabled) {
                        LanguageV2ScreenType.Download
                    } else if (LanguageIntroConfig.isLoadingEnabled) {
                        LanguageV2ScreenType.Loading
                    } else {
                        LanguageV2ScreenType.Language1
                    },
                    intentFlags = flags,
                )
            }

            LanguageFlow.Flow3 -> {
                listLanguageGroupV3.forEach {
                    it.isDefault = false
                    it.isChoose = false
                }
                LanguageV3Activity.start(
                    context,
                    screenType = if (LanguageIntroConfig.isDownloadingEnabled) {
                        LanguageV3ScreenType.Download
                    } else if (LanguageIntroConfig.isLoadingEnabled) {
                        LanguageV3ScreenType.Loading
                    } else {
                        LanguageV3ScreenType.Language1
                    },
                    flags = flags,
                )
            }

            LanguageFlow.Flow1 -> {
                Language.listLanguage.forEach {
                    it.isDefault = false
                    it.isChoose = false
                }
                LanguageActivity.start(
                    context,
                    screenType = if (LanguageIntroConfig.isDownloadingEnabled) {
                        LanguageScreenType.Download
                    } else if (LanguageIntroConfig.isLoadingEnabled) {
                        LanguageScreenType.Loading
                    } else {
                        LanguageScreenType.Language1
                    },
                    intentFlags = flags,
                )
            }
        }
    }
}
