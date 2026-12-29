package com.ag.sampleadsfirstflow.ui.language

import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic

/**
 * Remote-config state of the two intro screens that can run before the first language picker —
 * Downloading ("language 0") and Loading ("language 1") — plus the native preload split that
 * follows from it. Shared by every language flow (default / flow2 / flow3).
 *
 * One rule drives the split: whichever screen runs immediately BEFORE the first picker owns the
 * LANGUAGE_2 preload, so the picker's own native (LANGUAGE_1) and the one after it never compete
 * for the same request window.
 *
 * | downloading | loading | Splash preloads             | LANGUAGE_2 preloaded by |
 * |-------------|---------|-----------------------------|-------------------------|
 * | on          | on      | DOWNLOADING, LOADING, LANG_1| Loading screen          |
 * | on          | off     | DOWNLOADING, LANG_1         | Downloading screen      |
 * | off         | on      | LOADING, LANG_1             | Loading screen          |
 * | off         | off     | LANG_1, LANGUAGE_2          | Splash                  |
 */
object LanguageIntroConfig {

    val isDownloadingEnabled: Boolean get() = remoteLogic.languageDownloadingConfig.enableScreen

    val isLoadingEnabled: Boolean get() = remoteLogic.languageLoadingConfig.enableScreen

    /** No intro screen runs at all, so Splash has to preload LANGUAGE_2 itself. */
    val shouldSplashPreloadLanguage2: Boolean
        get() = !isDownloadingEnabled && !isLoadingEnabled

    /** Downloading is the last intro screen (Loading is off), so it owns the LANGUAGE_2 preload. */
    val shouldDownloadingPreloadLanguage2: Boolean get() = !isLoadingEnabled
}
