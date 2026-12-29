package com.ag.sampleadsfirstflow.ui.language.flow2

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityLanguageBinding
import com.ag.sampleadsfirstflow.ui.language.HeaderItem
import com.ag.sampleadsfirstflow.ui.language.ILangInterface
import com.ag.sampleadsfirstflow.ui.language.LanguageNextActivity
import com.ag.sampleadsfirstflow.ui.language.LanguageItem
import com.ag.sampleadsfirstflow.utils.Language
import com.ag.sampleadsfirstflow.utils.Language.listLanguage
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.invisible
import com.ag.sampleadsfirstflow.utils.extensions.moveItemToPosition
import com.ag.sampleadsfirstflow.utils.extensions.parcelable
import com.ag.sampleadsfirstflow.utils.extensions.visible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

abstract class LanguageV2Activity : BaseActivity<ActivityLanguageBinding>() {
    companion object {
        private const val ARG_SCREEN_TYPE = "ARG_SCREEN_TYPE"
        private const val ARG_OFFSET = "ARG_OFFSET"

        /** Shared singleton so a pick made on one screen survives into the next screen's separate Activity instance. */
        private val systemDefaultItem by lazy {
            LanguageItem(
                code = Language.cachedDeviceLanguage,
                name = "",
                flagId = R.drawable.ic_system_default,
                isSystemDefault = true,
            )
        }

        fun start(
            context: Context,
            screenType: LanguageV2ScreenType,
            scrollOffSetY: Int = 0,
            intentFlags: Int = 0,
            enableAnimation: Boolean = false,
            languageItem: LanguageItem? = null,
        ) {
            val clazz = when (screenType) {
                is LanguageV2ScreenType.Language1 -> Language1V2Activity::class.java
                is LanguageV2ScreenType.Language2 -> Language2V2Activity::class.java
                is LanguageV2ScreenType.Loading -> LanguageLoadingV2Activity::class.java
                is LanguageV2ScreenType.Download -> LanguageDownloadV2Activity::class.java
                is LanguageV2ScreenType.Applying -> LanguageApplyingV2Activity::class.java
                is LanguageV2ScreenType.Next -> LanguageNextActivity::class.java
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
            intent.parcelable<LanguageV2ScreenType>(ARG_SCREEN_TYPE)
        }.getOrNull() ?: LanguageV2ScreenType.Language1
    }

    private val languageAdapter by lazy { LfoSystemAdapter() }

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
        binding.flNativeAdSmall.gone()
        binding.btnAutoNext.setOnClickListener { triggerNextNow() }
        when (screenType) {
            is LanguageV2ScreenType.Download -> {
                binding.btnDone.invisible()
                binding.llProgress.visible()
                binding.clDownloadLanguage.visible()
            }

            is LanguageV2ScreenType.Language1 -> {
                binding.btnDone.invisible()
                setEnableButtonNext(false)
                startCountDownTime { goNext(LanguageV2ScreenType.Language2) }
            }

            is LanguageV2ScreenType.Language2 -> {
                binding.btnDone.visible()
                binding.btnDone.setOnClickListener {
                    countDownNextAction = { goNext(LanguageV2ScreenType.Applying) }
                    triggerNextNow()
                }
                setEnableButtonNext(true)
                startCountDownTime { goNext(LanguageV2ScreenType.Applying) }
            }

            is LanguageV2ScreenType.Loading -> {
                binding.btnDone.invisible()
                binding.llProgress.visible()
            }

            is LanguageV2ScreenType.Next -> {}

            is LanguageV2ScreenType.Applying -> {
                toggleLoading(true)
                binding.btnDone.visible()
                binding.btnDone.setOnClickListener {
                    jobCountDownNext?.cancel()
                    start(
                        this@LanguageV2Activity,
                        LanguageV2ScreenType.Next,
                        languageItem = getLanguageSelect()
                    )
                    finish()
                }
            }
        }
        runCatching { startTutorial() }
    }

    private fun startTutorial() {
        lifecycleScope.launch {
            delay(1000.milliseconds)
            languageAdapter.enableTutorialMode()
        }
    }

    private fun setupListLanguage() {
        val listLfo = getListLanguageLfo()
        if (screenType !is LanguageV2ScreenType.Language1) {
            listLfo.filterIsInstance<LanguageItem>().forEach { it.isDefault = false }
        }
        languageAdapter.submitList(listLfo)
        binding.rcvLanguage.layoutManager = LinearLayoutManager(this).also {
            it.scrollToPositionWithOffset(0, -1 * scrollOffSetY)
        }
        binding.rcvLanguage.adapter = languageAdapter
        languageAdapter.setOnItemSelected { item ->
            if (isLoadingScreen()) return@setOnItemSelected
            languageAdapter.selectItem(item)
            userSelectedLanguage(item)
        }
        if (isLoadingScreen()) {
            languageAdapter.setEnable(false)
        }
    }

    private fun getListLanguageLfo(): List<ILangInterface> {
        val deviceLanguage = Language.cachedDeviceLanguage
        systemDefaultItem.code = deviceLanguage
        val hasDeviceLanguage =
            listLanguage.any { it.code.equals(deviceLanguage, ignoreCase = true) }
        val orderedLanguages = if (hasDeviceLanguage) {
            listLanguage.moveItemToPosition(3) { it.code.equals(deviceLanguage, ignoreCase = true) }
        } else {
            listLanguage
        }
        orderedLanguages.forEach {
            it.isDefault = hasDeviceLanguage && it.code.equals(deviceLanguage, ignoreCase = true)
        }
        if (screenType is LanguageV2ScreenType.Language1 && orderedLanguages.none { it.isChoose }) {
            systemDefaultItem.isChoose = true
        }
        return mutableListOf<ILangInterface>(
            HeaderItem(R.string.defaults),
            systemDefaultItem,
            HeaderItem(R.string.all_language),
        ).apply { addAll(orderedLanguages) }
    }

    /** Currently selected language, falling back to the system-default entry when nothing was explicitly chosen. */
    protected fun getLanguageSelect(): LanguageItem =
        languageAdapter.getSelectedLanguage() ?: systemDefaultItem

    open fun userSelectedLanguage(item: LanguageItem) {}

    protected fun goNext(next: LanguageV2ScreenType) {
        cancelCountDown()
        val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
        start(this, next, offSetY, enableAnimation = true, languageItem = getLanguageSelect())
        finish()
    }

    private var jobTimeCountDown: Job? = null
    private var countDownRemainingMs: Long = 0L
    private var countDownShowTimer: Boolean = true
    private var countDownNextAction: (() -> Unit)? = null
    private var isCountDownPaused: Boolean = false

    fun toggleLoading(isVisible: Boolean) {
        binding.llLoading.isVisible = isVisible
        binding.llLoading.isClickable = isVisible
        binding.llLoading.isFocusable = isVisible
    }

    fun startCountDownTime(
        customTimeMs: Long? = null,
        showTimer: Boolean = true,
        nextAction: () -> Unit = {}
    ) {
        if (!IsSkipControl.isSkip()) {
            binding.btnAutoNext.gone()
            return
        }
        jobTimeCountDown?.cancel()
        jobTimeCountDown = null
        countDownRemainingMs = customTimeMs ?: 5000L
        countDownShowTimer = showTimer
        countDownNextAction = nextAction
        isCountDownPaused = false
        launchCountDown()
    }

    private fun launchCountDown() {
        jobTimeCountDown?.cancel()
        jobTimeCountDown = lifecycleScope.launch(Dispatchers.Main) {
            while (isActive && countDownRemainingMs > 0) {
                binding.btnAutoNext.visible()
                if (countDownShowTimer) {
                    binding.tvTimeAutoNext.apply {
                        visibility = View.VISIBLE
                        text = getString(
                            R.string.auto_select_in,
                            "${countDownRemainingMs / 1000}"
                        )
                    }
                }
                delayWhileOnline(1000)
                countDownRemainingMs -= 1000
            }

            if (countDownRemainingMs <= 0) {
                val action = countDownNextAction
                clearCountDownState()
                action?.invoke()
            }
        }
    }

    protected fun isCountDownActive(): Boolean = jobTimeCountDown?.isActive == true

    private fun resumeCountDownIfPaused(): Boolean {
        if (!isCountDownPaused || countDownRemainingMs <= 0 || countDownNextAction == null) return false
        isCountDownPaused = false
        launchCountDown()
        return true
    }

    fun setEnableButtonNext(isEnable: Boolean) {
        binding.btnAutoNext.isEnabled = isEnable
        binding.btnAutoNext.isSelected = isEnable
    }

    private fun pauseCountDown() {
        if (jobTimeCountDown?.isActive != true) return
        isCountDownPaused = true
        jobTimeCountDown?.cancel()
        jobTimeCountDown = null
    }

    private fun clearCountDownState() {
        jobTimeCountDown?.cancel()
        jobTimeCountDown = null
        countDownRemainingMs = 0L
        countDownNextAction = null
        isCountDownPaused = false
    }

    fun cancelCountDown() {
        clearCountDownState()
    }

    /** Skip the running countdown and fire its pending action immediately (Next button tap). */
    fun triggerNextNow() {
        val action = countDownNextAction
        clearCountDownState()
        action?.invoke()
    }

    private var jobCountDownNext: Job? = null

    /** Progress-bar driven auto-skip used by the Downloading/Loading/Applying screens. */
    fun countDownSkip(
        totalDuration: Long,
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
            if (isActive) onEnd()
        }
    }

    override fun onPause() {
        super.onPause()
        jobCountDownNext?.cancel()
        pauseCountDown()
    }

    override fun onResume() {
        super.onResume()
        resumeCountDownIfPaused()
        handleBackPress()
    }

    private fun isLoadingScreen(): Boolean {
        return screenType is LanguageV2ScreenType.Loading
    }

    private fun handleBackPress() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishAffinity()
            }
        })
    }

    open fun touchScreen() {}
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) {
            touchScreen()
        }
        return super.dispatchTouchEvent(ev)
    }
}
