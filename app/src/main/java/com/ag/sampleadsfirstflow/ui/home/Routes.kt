package com.ag.sampleadsfirstflow.ui.home

import com.ag.sampleadsfirstflow.ui.editor.CustomTab
import com.ag.sampleadsfirstflow.ui.editor.EditorTarget

/** Route của NavHost trong MainActivity. */
object Routes {
    const val ARG_TARGET = "target"
    const val ARG_TAB = "tab"
    const val ARG_PRESET = "presetId"
    const val ARG_THEME = "themeId"

    /** Giá trị của tham số id không được truyền; id thật luôn >= 0. */
    const val NO_ID = -1

    const val MAIN = "main"
    const val THEMES = "themes"
    const val SETTINGS = "settings"
    const val LANGUAGE = "language"
    const val GUIDE = "guide"
    const val EDITOR = "editor/{$ARG_TARGET}?$ARG_TAB={$ARG_TAB}&$ARG_PRESET={$ARG_PRESET}&$ARG_THEME={$ARG_THEME}"

    fun editor(target: EditorTarget) = "editor/${target.key}"

    fun custom(tab: CustomTab = CustomTab.BATTERY, presetId: Int = NO_ID, themeId: Int = NO_ID) =
        "editor/${EditorTarget.Custom.key}?$ARG_TAB=${tab.key}&$ARG_PRESET=$presetId&$ARG_THEME=$themeId"
}
