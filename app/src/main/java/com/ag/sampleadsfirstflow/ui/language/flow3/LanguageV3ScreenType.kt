package com.ag.sampleadsfirstflow.ui.language.flow3

import android.os.Parcelable
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ui.language.LanguageGroupItem
import kotlinx.parcelize.Parcelize

sealed class LanguageV3ScreenType : Parcelable {
    @Parcelize
    data object Download : LanguageV3ScreenType()

    @Parcelize
    data object Loading : LanguageV3ScreenType()
    @Parcelize
    data object Language1 : LanguageV3ScreenType()

    @Parcelize
    data object Drop : LanguageV3ScreenType()

    @Parcelize
    data object Language2 : LanguageV3ScreenType()
    @Parcelize
    data object Next : LanguageV3ScreenType()
    @Parcelize
    data object Applying : LanguageV3ScreenType()
}


val listLanguageGroupV3 = listOf(
    LanguageGroupItem(
        flagId = R.drawable.ic_flag_uk,
        name = "British",
        code = "en_GB",
        groupParentName = "English"
    ),
    LanguageGroupItem(flagId = R.drawable.ic_flag_american, name = "American", code = "en_US", groupParentName = "English"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Indian", code = "en_IN", groupParentName = "English"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_south_african, name = "South African", code = "en_ZA", groupParentName = "English"),
    // Portuguese group
    LanguageGroupItem(flagId = R.drawable.ic_flag_brazil, name = "Brazilian", code = "pt_BR", groupParentName = "Portuguese"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_european, name = "European", code = "pt", groupParentName = "Portuguese"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_african, name = "African", code = "pt_AO", groupParentName = "Portuguese"),
    // Spanish group
    LanguageGroupItem(flagId = R.drawable.ic_flag_castilian, name = "Castilian", code = "es", groupParentName = "Spanish"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_mexico, name = "Mexican", code = "es_MX", groupParentName = "Spanish"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_rioplatense, name = "Rioplatense", code = "es_AR", groupParentName = "Spanish"),
    // Arabic group
    LanguageGroupItem(flagId = R.drawable.ic_flag_arabic, name = "Egypt", code = "ar", groupParentName = "Arabic"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_arabic, name = "Quata", code = "ar_QA", groupParentName = "Arabic"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_arabic, name = "Kuwait", code = "ar_KW", groupParentName = "Arabic"),
    // Russian group
    LanguageGroupItem(flagId = R.drawable.ic_flag_russia, name = "Standar", code = "ru", groupParentName = "Russian"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_russia, name = "Northern Dialects", code = "ru_NO", groupParentName = "Russian"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_russia, name = "Southern Dialects", code = "ru_SO", groupParentName = "Russian"),
    // Singles
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Hindi", code = "hi"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_france, name = "French", code = "fr"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_south_korea, name = "Korean", code = "ko"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_bulgary, name = "Bulgarian", code = "bg"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_czech, name = "Czech", code = "cs"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_denmark, name = "Danish", code = "da"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_germany, name = "German", code = "de"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_greek, name = "Greek", code = "el"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_iran, name = "Persian", code = "fa_IR"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_finland, name = "Finnish", code = "fi"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_filipino, name = "Filipino", code = "fil"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Gujarati", code = "gu"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_hungary, name = "Hungarian", code = "hu"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_indonesia, name = "Indonesian", code = "in"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_italy, name = "Italian", code = "it"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_israel, name = "Hebrew", code = "iw"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_japan, name = "Japanese", code = "ja"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Kannada", code = "kn"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Malayalam", code = "ml"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Marathi", code = "mr"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_malaysia, name = "Malay", code = "ms"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_netherlands, name = "Dutch", code = "nl"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_pakistan, name = "Punjabi", code = "pa"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_poland, name = "Polish", code = "pl"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_romania, name = "Romanian", code = "ro"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_serbia, name = "Serbian", code = "sr"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_sweden, name = "Swedish", code = "sv"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Tamil", code = "ta"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_india, name = "Telugu", code = "te"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_thailand, name = "Thai", code = "th"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_turkey, name = "Turkish", code = "tr"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_ukraine, name = "Ukrainian", code = "uk"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_pakistan, name = "Urdu", code = "ur"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_china, name = "Chinese (Simplified)", code = "zh"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_taiwan, name = "Chinese (Traditional)", code = "zh_TW"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_vietnam, name = "Vietnamese", code = "vi"),
    LanguageGroupItem(flagId = R.drawable.ic_flag_pakistan, name = "Urdu (Pakistan)", code = "ur_PK"),
)

val groupHeaderFlagsV3 = mapOf(
    "Portuguese" to R.drawable.ic_flag_portugal,
    "Spanish" to R.drawable.ic_flag_spain,
    "Arabic" to R.drawable.ic_flag_arabic,
    "Russian" to R.drawable.ic_flag_russia,
)