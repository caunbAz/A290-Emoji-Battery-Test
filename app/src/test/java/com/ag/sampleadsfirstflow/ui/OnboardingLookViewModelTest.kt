package com.ag.sampleadsfirstflow.ui

import androidx.lifecycle.SavedStateHandle
import com.ag.sampleadsfirstflow.ui.onboarding.OnboardingBuddy
import com.ag.sampleadsfirstflow.ui.onboarding.OnboardingLookViewModel
import com.ag.sampleadsfirstflow.ui.onboarding.OnboardingStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingLookViewModelTest {

    @Test
    fun `starts with the first buddy and color`() {
        val viewModel = OnboardingLookViewModel(SavedStateHandle())
        assertEquals(OnboardingBuddy.SUNNY, viewModel.buddy.value)
        assertEquals(OnboardingStyle.MINT, viewModel.style.value)
    }

    @Test
    fun `selection survives recreation through the saved state`() {
        val savedState = SavedStateHandle()
        OnboardingLookViewModel(savedState).apply {
            selectBuddy(OnboardingBuddy.ORBIT)
            selectStyle(OnboardingStyle.HONEY)
        }
        val restored = OnboardingLookViewModel(savedState)
        assertEquals(OnboardingBuddy.ORBIT, restored.buddy.value)
        assertEquals(OnboardingStyle.HONEY, restored.style.value)
    }
}
