package com.ag.sampleadsfirstflow.ui.language.default

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

sealed class LanguageScreenType : Parcelable {


    @Parcelize
    data object Download : LanguageScreenType()

    @Parcelize
    data object Loading : LanguageScreenType()
    @Parcelize
    data object Language1 : LanguageScreenType()

    @Parcelize
    data object Language2 : LanguageScreenType()
    @Parcelize
    data object Applying : LanguageScreenType()
    @Parcelize
    data object Next : LanguageScreenType()
}