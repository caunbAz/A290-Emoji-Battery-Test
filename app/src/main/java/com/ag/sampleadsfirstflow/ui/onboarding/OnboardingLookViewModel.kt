package com.ag.sampleadsfirstflow.ui.onboarding

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.ag.sampleadsfirstflow.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class OnboardingBuddy(@param:DrawableRes val image: Int, @param:StringRes val label: Int) {
    SUNNY(R.drawable.img_buddy_sunny, R.string.buddy_sunny),
    MOCHI(R.drawable.img_buddy_mochi, R.string.buddy_mochi),
    SPLASH(R.drawable.img_buddy_splash, R.string.buddy_splash),
    JELLY(R.drawable.img_buddy_jelly, R.string.buddy_jelly),
    ORBIT(R.drawable.img_buddy_orbit, R.string.buddy_orbit),
    DISCO(R.drawable.img_buddy_disco, R.string.buddy_disco),
}

enum class OnboardingStyle(@param:ColorRes val color: Int, @param:StringRes val label: Int) {
    MINT(R.color.style_mint, R.string.style_mint),
    BERRY(R.color.style_berry, R.string.style_berry),
    HONEY(R.color.style_honey, R.string.style_honey),
}

/** Buddy and color picked on the onboarding pages; shared by the pages through the activity. */
class OnboardingLookViewModel(private val savedState: SavedStateHandle) : ViewModel() {
    val buddy: StateFlow<OnboardingBuddy> =
        savedState.getStateFlow(KEY_BUDDY, OnboardingBuddy.SUNNY)
    val style: StateFlow<OnboardingStyle> =
        savedState.getStateFlow(KEY_STYLE, OnboardingStyle.MINT)

    private val _artHeight = MutableStateFlow(0)

    /** Height in px left for the page art above the text; 0 until the activity is laid out. */
    val artHeight: StateFlow<Int> = _artHeight.asStateFlow()

    fun selectBuddy(buddy: OnboardingBuddy) {
        savedState[KEY_BUDDY] = buddy
    }

    fun selectStyle(style: OnboardingStyle) {
        savedState[KEY_STYLE] = style
    }

    fun onArtHeightChanged(height: Int) {
        _artHeight.value = height
    }

    private companion object {
        const val KEY_BUDDY = "buddy"
        const val KEY_STYLE = "style"
    }
}
