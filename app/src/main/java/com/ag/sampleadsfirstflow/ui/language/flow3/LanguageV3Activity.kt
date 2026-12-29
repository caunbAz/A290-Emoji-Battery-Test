package com.ag.sampleadsfirstflow.ui.language.flow3

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityLanguageBinding
import com.ag.sampleadsfirstflow.ui.language.LanguageNextActivity
import com.ag.sampleadsfirstflow.ui.language.LanguageGroupItem
import com.ag.sampleadsfirstflow.ui.language.LanguageItem as LangApplyItem
import com.ag.sampleadsfirstflow.utils.Language
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.invisible
import com.ag.sampleadsfirstflow.utils.extensions.parcelable
import com.ag.sampleadsfirstflow.utils.extensions.visible
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

abstract class LanguageV3Activity : BaseActivity<ActivityLanguageBinding>() {
    override fun isApplyLanguage(): Boolean {
        return false
    }

    companion object {
        private const val ARG_SCREEN_TYPE = "ARG_SCREEN_TYPE"
        private const val ARG_OFFSET = "ARG_OFFSET"
        private const val ARG_SELECTED_CODE = "ARG_SELECTED_CODE"
        private const val ARG_EXPAND_GROUP = "ARG_EXPAND_GROUP"
        private const val ARG_FLAG_SELECT_GROUP = "ARG_FLAG_SELECT_GROUP"
        private const val ARG_PREVIOUS_PLACEMENT = "ARG_PREVIOUS_PLACEMENT"

        fun start(
            context: Context,
            screenType: LanguageV3ScreenType,
            scrollOffSetY: Int = 0,
            expandGroupName: String? = null,
            selectedCode: String? = null,
            flags: Int = 0,
            enableAnimation: Boolean = false,
            languageItem: LangApplyItem? = null,
            flagSelectGroup : Boolean  = false,
            /** Native of the screen being left; the target screen borrows its cached ad on entry. */
            previousPlacement: NativePlacement? = null,
        ) {
            val clazz = when (screenType) {
                is LanguageV3ScreenType.Download -> LanguageDownloadV3Activity::class.java
                is LanguageV3ScreenType.Loading -> LanguageLoadingV3Activity::class.java
                is LanguageV3ScreenType.Language1 -> Language1V3Activity::class.java
                is LanguageV3ScreenType.Drop -> LanguageDropActivity::class.java
                is LanguageV3ScreenType.Language2 -> Language2V3Activity::class.java
                is LanguageV3ScreenType.Next -> LanguageNextActivity::class.java
                is LanguageV3ScreenType.Applying -> LanguageApplyingV3Activity::class.java
            }
            if (clazz == LanguageNextActivity::class.java) {
                languageItem?.let { Language.changeLanguage(context, it.code) }
            }
            context.startActivity(Intent(context, clazz).apply {
                putExtra(ARG_SCREEN_TYPE, screenType)
                putExtra(ARG_OFFSET, scrollOffSetY)
                putExtra(ARG_FLAG_SELECT_GROUP, flagSelectGroup)
                expandGroupName?.let { putExtra(ARG_EXPAND_GROUP, it) }
                selectedCode?.let { putExtra(ARG_SELECTED_CODE, it) }
                previousPlacement?.let { putExtra(ARG_PREVIOUS_PLACEMENT, it.name) }
                languageItem?.let { putExtra(LanguageNextActivity.ITEM_LANGUAGE, it) }
                if (enableAnimation) {
                    addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                }
                addFlags(flags)
            })
        }
    }

    override fun isDisplayCutout(): Boolean {
        return screenType is LanguageV3ScreenType.Download
    }

    private var jobCountDown: Job? = null
    private val screenType by lazy {
        runCatching {
            intent.parcelable<LanguageV3ScreenType>(ARG_SCREEN_TYPE)
        }.getOrNull() ?: LanguageV3ScreenType.Language1
    }
    private val scrollOffSetY by lazy {
        runCatching { intent.getIntExtra(ARG_OFFSET, 0) }.getOrNull() ?: 0
    }
    val isSelectGroup by lazy {
        runCatching { intent.getBooleanExtra(ARG_FLAG_SELECT_GROUP, false) }.getOrNull() ?: false
    }

    private val incomingSelectedCode by lazy {
        runCatching { intent.getStringExtra(ARG_SELECTED_CODE) }.getOrNull()
    }
    private val incomingExpandGroup by lazy {
        runCatching { intent.getStringExtra(ARG_EXPAND_GROUP) }.getOrNull()
    }

    /**
     * Native of the screen the user came from, when the caller passed one. A screen whose own ad is
     * only loaded on arrival (the drop screen) shows this cached ad first so the slot is never empty.
     */
    protected val previousPlacement: NativePlacement? by lazy {
        runCatching {
            intent.getStringExtra(ARG_PREVIOUS_PLACEMENT)?.let { NativePlacement.valueOf(it) }
        }.getOrNull()
    }

    val groupItemAdapter by lazy { LanguageGroupItemAdapter() }

    override fun inflateBinding(layoutInflater: LayoutInflater) =
        ActivityLanguageBinding.inflate(layoutInflater)

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) {
            onScreenTouched()
        }
        return super.dispatchTouchEvent(ev)
    }

    open fun onScreenTouched() {}

    /** Progress-bar driven auto-skip used by the Downloading/Loading/GroupApplying screens. */
    fun countDownSkip(
        totalDuration: Long,
        onProgress: (progress: Int) -> Unit = {},
        onEnd: () -> Unit = {}
    ) {
        jobCountDown?.cancel()
        jobCountDown = lifecycleScope.launch {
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
        jobCountDown?.cancel()
    }

    override fun onResume() {
        super.onResume()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishAffinity()
            }
        })
    }

    override fun updateUI(savedInstanceState: Bundle?) {
        setupLanguageList()
        binding.llProgress.gone()
        binding.clDownloadLanguage.gone()
        binding.llLoading.gone()
        when (screenType) {
            is LanguageV3ScreenType.Download -> {
                binding.llProgress.visible()
                groupItemAdapter.setEnabled(false)
                binding.clDownloadLanguage.visible()
            }

            is LanguageV3ScreenType.Loading -> {
                binding.llProgress.visible()
                groupItemAdapter.setEnabled(false)
            }

            is LanguageV3ScreenType.Language1 -> {
                binding.btnDone.invisible()
                groupItemAdapter.setVisibleLavClick(true)
            }

            is LanguageV3ScreenType.Drop -> {
                groupItemAdapter.setVisibleLavClick(false)
                if (groupItemAdapter.getSelectedLanguage() != null) {
                    binding.btnDone.visible()
                } else {
                    binding.btnDone.invisible()
                }
                binding.btnDone.setOnClickListener {
                    val selected = groupItemAdapter.getSelectedLanguage()
                    navigateToNextScreen(
                        selected ?: LanguageGroupItem(
                            code = Language.cachedDeviceLanguage,
                            name = "",
                            flagId = 0,
                            isDefault = true
                        )
                    )
                }
            }

            is LanguageV3ScreenType.Applying -> {
                binding.llLoading.visible()
                groupItemAdapter.setEnabled(true)
            }

            is LanguageV3ScreenType.Next -> {
            }

            is LanguageV3ScreenType.Language2 -> {
                binding.btnDone.visible()
                groupItemAdapter.setVisibleLavClick(false)
                binding.btnDone.setOnClickListener {
                    val selected = groupItemAdapter.getSelectedLanguage()
                    navigateToNextScreen(
                        selected ?: LanguageGroupItem(
                            code = Language.cachedDeviceLanguage,
                            name = "",
                            flagId = 0,
                            isDefault = true
                        )
                    )
                }
            }
        }
    }

    private fun setupLanguageList() {
        groupItemAdapter.buildFromGroupItems(
            listLanguageGroupV3,
            selectedCode = incomingSelectedCode,
            expandGroupName = incomingExpandGroup,
            isApplySelected = false,
            groupHeaderFlags = groupHeaderFlagsV3,
            includeSystemDefault = false
        )

        binding.rcvLanguage.layoutManager = LinearLayoutManager(this).also {
            it.scrollToPositionWithOffset(0, -1 * scrollOffSetY)
        }
        binding.rcvLanguage.adapter = groupItemAdapter
        groupItemAdapter.setSelectGroupHeader { parentName ->
            onUserInteracted()
            if (screenType is LanguageV3ScreenType.Language1) {
                val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
                start(
                    this,
                    LanguageV3ScreenType.Drop,
                    offSetY,
                    expandGroupName = parentName,
                    enableAnimation = true,
                    flagSelectGroup = true,
                    previousPlacement = NativePlacement.LANGUAGE_1,
                )
                finish()
            } else if (screenType is LanguageV3ScreenType.Language2 && !isSelectGroup) {
                val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
                start(
                    this,
                    LanguageV3ScreenType.Drop,
                    offSetY,
                    selectedCode = groupItemAdapter.getSelectedLanguage()?.code,
                    expandGroupName = parentName,
                    enableAnimation = true, flagSelectGroup = isSelectGroup,
                    previousPlacement = NativePlacement.LANGUAGE_2,
                )
                finish()
            }
        }.setOnLanguageSelected { item ->
            onUserInteracted()
            if (screenType is LanguageV3ScreenType.Language1) {
                val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
                start(
                    this,
                    LanguageV3ScreenType.Language2,
                    offSetY,
                    selectedCode = item.code,
                    enableAnimation = true,
                    flagSelectGroup = false
                )
                finish()
            } else if (screenType is LanguageV3ScreenType.Drop && isSelectGroup) {
                binding.btnDone.visible()
                val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
                start(
                    this,
                    LanguageV3ScreenType.Language2,
                    offSetY,
                    selectedCode = item.code,
                    enableAnimation = true,
                    flagSelectGroup =  isSelectGroup
                )
                finish()
            }
        }
    }

    open fun onUserInteracted() {}

    fun navigateToLangLoading() {
        groupItemAdapter.autoSelectDefault()
        val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
        start(
            this,
            LanguageV3ScreenType.Loading,
            offSetY,
            selectedCode = null,
            enableAnimation = true
        )
        finish()
    }

    fun navigateToLang1() {
        groupItemAdapter.autoSelectDefault()
        val offSetY = binding.rcvLanguage.computeVerticalScrollOffset()
        start(this, LanguageV3ScreenType.Language1, offSetY, selectedCode = null,  enableAnimation = true)
        finish()
    }

    fun navigateToNextScreen(language: LanguageGroupItem) {
        start(this, LanguageV3ScreenType.Applying, selectedCode = language.code,   enableAnimation = true)
        finish()
    }

    private fun resolveSelectedLanguage(): LanguageGroupItem {
        val code = incomingSelectedCode
        return listLanguageGroupV3.find { it.code == code } ?: LanguageGroupItem(
            code = code ?: Language.cachedDeviceLanguage,
            name = "",
            flagId = 0,
            isDefault = true
        )
    }

    protected fun proceedToApply() {
        val language = resolveSelectedLanguage()
        start(
            this,
            LanguageV3ScreenType.Next,
            languageItem = LangApplyItem(
                code = language.code,
                name = language.name,
                flagId = language.flagId
            ),
            enableAnimation = false
        )
        finish()
    }

}
