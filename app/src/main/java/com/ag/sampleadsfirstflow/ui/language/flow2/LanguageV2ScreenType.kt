package com.ag.sampleadsfirstflow.ui.language.flow2

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

sealed class LanguageV2ScreenType : Parcelable {


    @Parcelize
    data object Download : LanguageV2ScreenType()

    @Parcelize
    data object Loading : LanguageV2ScreenType()
    @Parcelize
    data object Language1 : LanguageV2ScreenType()

    @Parcelize
    data object Language2 : LanguageV2ScreenType()
    @Parcelize
    data object Applying : LanguageV2ScreenType()
    @Parcelize
    data object Next : LanguageV2ScreenType()
}