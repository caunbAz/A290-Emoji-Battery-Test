package com.ag.sampleadsfirstflow.di

import android.content.Context
import android.content.SharedPreferences
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepository
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepositoryImpl
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySwitch
import com.ag.sampleadsfirstflow.data.repository.StickerEditingState
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarMetrics
import com.ag.sampleadsfirstflow.utils.PreferenceHelper
import com.ag.sampleadsfirstflow.utils.permission.AccessibilityPermissionManager
import org.koin.android.ext.koin.androidApplication
import org.koin.dsl.module

val appModule = module {
    single<SharedPreferences> {
        androidApplication().getSharedPreferences(
            PreferenceHelper.PREFS_NAME,
            Context.MODE_PRIVATE
        )
    }
    single { PreferenceHelper(get()) }
    single { EmojiBatteryCatalog(androidApplication()) }
    single<EmojiBatterySettingsRepository> {
        EmojiBatterySettingsRepositoryImpl(
            androidApplication().getSharedPreferences(EmojiBatterySettingsRepositoryImpl.PREFS_NAME, Context.MODE_PRIVATE),
        )
    }
    single { StickerEditingState() }
    single { AccessibilityPermissionManager(androidApplication()) }
    single { StatusBarMetrics(androidApplication()) }
    single { EmojiBatterySwitch(get(), get()) }
}
