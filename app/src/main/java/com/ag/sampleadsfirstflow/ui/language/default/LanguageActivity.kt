package com.ag.sampleadsfirstflow.ui.language.default

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ag.sampleadsfirstflow.ads.native.NativePlacement

import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityLanguageBinding
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.ui.language.LanguageNextActivity
import com.ag.sampleadsfirstflow.ui.language.LanguageItem
import com.ag.sampleadsfirstflow.utils.Language
import com.ag.sampleadsfirstflow.utils.Language.listLanguage
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.invisible
import com.ag.sampleadsfirstflow.utils.extensions.moveItemToPosition
import com.ag.sampleadsfirstflow.utils.extensions.parcelable
import com.ag.sampleadsfirstflow.utils.extensions.visible
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

abstract class LanguageActivity : BaseActivity<ActivityLanguageBinding>() {
    companion object {
        private const val ARG_SCREEN_TYPE = "ARG_SCREEN_TYPE"
        private const val ARG_OFFSET = "ARG_OFFSET"

        fun start(
            context: Context,
            screenType: LanguageScreenType,
            scrollOffSetY: Int = 0,
            intentFlags: Int = 0,
            enableAnimation: Boolean = false,
            languageItem: LanguageItem? = null,
        ) {
            val clazz = when (screenType) {
                is LanguageScreenType.Language1 -> Language1Activity::class.java
                is LanguageScreenType.Language2 -> Language2Activity::class.java
                is LanguageScreenType.Loading -> LanguageLoadingActivity::class.java
                is LanguageScreenType.Download -> LanguageDownloadActivity::class.java
                is LanguageScreenType.Applying -> LanguageApplyingActivity::class.java
                is LanguageScreenType.Next -> LanguageNextActivity::class.java
            }
            if (clazz == LanguageNextActivity::class.java) {
                languageItem?.let { Language.changeLanguage(context, it.code) }
            }
            val intent = Intent(context, clazz)
            intent.putExtra(ARG_SCREEN_TYPE, screenType)
            intent.putExtra(ARG_OFFSET, scrollOffSetY)
            languageItem?.let { intent.putExtra(LanguageNextActivity.ITEM_LANGUAGE, it) }
            intent.addFlags(intentFlags)
            if (enableAnimation) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            context.startActivity(intent)
        }
    }

    private val screenType by lazy {
        runCatching {
            intent.parcelable<LanguageScreenType>(ARG_SCREEN_TYPE)
        }.getOrNull() ?: LanguageScreenType.Language1
    }

    private var jobCountDownNext: Job? = null
    private val languageAdapter by lazy { LfoAdapter() }

    private val incomingLanguageItem by lazy {
        runCatching {
            intent.extras?.parcelable<LanguageItem>(LanguageNextActivity.ITEM_LANGUAGE)
        }.getOrNull()
    }

    private val scrollOffSetY by lazy {
        runCatching {
            intent.getIntExtra(ARG_OFFSET, 0)
        }.getOrNull() ?: 0
    }

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityLanguageBinding {
        return ActivityLanguageBinding.inflate(layoutInflater)
    }

    override fun isApplyLanguage(): Boolean = false

    override fun updateUI(savedInstanceState: Bundle?) {
        setupListLanguage()
        binding.clDownloadLanguage.gone()
        binding.flNativeAdSmall.isVisible = NativePlacement.LANGUAGE_SMALL.canShowAds() && IsSkipControl.isSkip()
        when (screenType) {
            is LanguageScreenType.Download -> {
                binding.btnDone.invisible()
                binding.llProgress.visible()
                binding.clDownloadLanguage.visible()
            }

            is LanguageScreenType.Language1 -> {
                binding.btnDone.invisible()
            }

            is LanguageScreenType.Language2 -> {
                binding.btnDone.visible()
                binding.btnDone.setOnClickListener {
                    languageAdapter.getLanguageSelected()?.let {
                        start(
                            this@LanguageActivity,
                            LanguageScreenType.Applying,
                            enableAnimation = true,
                            languageItem = it,
                        )
                    }
                }
            }

            is LanguageScreenType.Loading -> {
                binding.btnDone.invisible()
                binding.llProgress.visible()
            }

            is LanguageScreenType.Next -> {}
            is LanguageScreenType.Applying -> {
                binding.llLoading.visible()
                binding.btnDone.visible()
                binding.btnDone.setOnClickListener {
                    start(
                        this@LanguageActivity,
                        LanguageScreenType.Next,
                        languageItem = getLanguageSelect(),
                    )
                }
            }
        }
        runCatching { startTutorial() }
    }

    private fun startTutorial() {
        lifecycleScope.launch {
            delay(1000.milliseconds)
            languageAdapter.startTutorial()
        }
    }

    private fun setupListLanguage() {
        val listLfo = getListLanguageLfo()
        if (screenType !is LanguageScreenType.Language1) {
            listLfo.forEach { it.isDefault = false }
        }
        languageAdapter.submitList(listLfo)
        binding.rcvLanguage.layoutManager = LinearLayoutManager(this).also {
            it.scrollToPositionWithOffset(0, -1 * scrollOffSetY)
        }
        binding.rcvLanguage.adapter = languageAdapter
        languageAdapter.setOnItemSelected { item ->
            if (isLoadingScreen()) return@setOnItemSelected
            languageAdapter.selectedItem(item)
            if (screenType is LanguageScreenType.Language1) {
                val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
                start(
                    this,
                    LanguageScreenType.Language2,
                    offSetY,
                    enableAnimation = true,
                    languageItem = item,
                )
                finish()
            }
        }
        if (isLoadingScreen()) {
            languageAdapter.setEnable(false)
        }
    }

    /** Currently selected language, falling back to the first list entry when nothing was explicitly chosen. */
    protected fun getLanguageSelect(): LanguageItem =
        languageAdapter.getLanguageSelected()
            ?: incomingLanguageItem
            ?: listLanguage.first()

    private fun getListLanguageLfo(): List<LanguageItem> {
        val deviceLanguage = Language.cachedDeviceLanguage
        val indexLanguageDevice = listLanguage.indexOfFirst { it.code == deviceLanguage }
        val listLfo = if (indexLanguageDevice != -1) {
            listLanguage[indexLanguageDevice].isDefault = true
            listLanguage.moveItemToPosition(3) { it.code == deviceLanguage }
        } else {
            listLanguage[0].isDefault = true
            listLanguage
        }
        return listLfo
    }

    fun countDownSkip(
        totalDuration: Long = remoteLogic.languageLoadingConfig.showTimeMs,
        onProgress: (progress: Int) -> Unit = {},
        onEnd: () -> Unit = {}
    ) {
        jobCountDownNext?.cancel()
        jobCountDownNext = lifecycleScope.launch {
            val maxProgress = 100
            for (progress in 0..maxProgress) {
                if (!isActive) return@launch
                onProgress(progress)
                delayWhileOnline(totalDuration / maxProgress)
            }
            binding.progressIndicator.progress = maxProgress
            if(isActive) onEnd()

        }
    }

    override fun onPause() {
        super.onPause()
        jobCountDownNext?.cancel()
    }

    private fun isLoadingScreen(): Boolean {
        return screenType is LanguageScreenType.Loading
    }

    override fun onResume() {
        super.onResume()
        handleBackPress()
    }

    private fun handleBackPress() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishAffinity()
            }
        })
    }
}
