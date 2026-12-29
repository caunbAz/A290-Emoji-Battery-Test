package com.ag.sampleadsfirstflow.remoteconfig

import android.app.Application
import android.os.SystemClock
import com.ag.sampleadsfirstflow.remoteconfig.config.RemoteAdsConfiguration
import com.ag.sampleadsfirstflow.remoteconfig.config.RemoteLogicConfiguration
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

val remoteAds get() = RemoteAdsConfiguration.getInstance()
val remoteLogic get() = RemoteLogicConfiguration.getInstance()

object RemoteInitializer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** true once the FIRST fetch has completed (whether it succeeded or failed). */
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    /** Tăng sau mỗi lần ghi giá trị remote xuống bộ nhớ máy; nơi cần đọc lại config thì collect. */
    private val _syncVersion = MutableStateFlow(0)
    val syncVersion: StateFlow<Int> = _syncVersion.asStateFlow()

    private var isFetchStarted = false

    /** Uptime of the last fetch in THIS process; -1 if never fetched. */
    @Volatile
    private var lastFetchAt = -1L

    /** false if the last fetch failed (e.g. app opened offline), so the next one must run. */
    @Volatile
    private var isLastFetchSuccess = false

    private const val FETCH_INTERVAL_MS = 60L * 60L * 1000L // 1h
    private const val RECONNECT_FETCH_ATTEMPTS = 3
    private const val RECONNECT_RETRY_DELAY_MS = 1_000L

    fun init(application: Application) {
        listOf(
            RemoteAdsConfiguration.getInstance(),
            RemoteLogicConfiguration.getInstance(),
        ).forEach { it.init(application) }
    }

    private fun sync(remoteConfig: FirebaseRemoteConfig) {
        listOf(
            RemoteAdsConfiguration.getInstance(),
            RemoteLogicConfiguration.getInstance(),
        ).forEach { it.sync(remoteConfig) }
        _syncVersion.update { it + 1 }
    }

    /**
     * Start fetching remote config right in Application.onCreate (instead of waiting for Splash).
     * Calling it multiple times fetches only once; the result is published via [isReady].
     */
    fun startFetch(isDebug: Boolean) {
        if (isFetchStarted) return
        isFetchStarted = true
        scope.launch {
            setupRemoteConfig(isDebug)
            _isReady.value = true
        }
    }

    /** Suspend until [isReady] first emits true. */
    suspend fun awaitReady() {
        isReady.first { it }
    }

    /**
     * Same process: debug always refetches; release refetches only if the last fetch failed or is
     * older than [FETCH_INTERVAL_MS] (1h). Returns immediately if no refetch is needed.
     */
    suspend fun refetchIfNeeded(isDebug: Boolean) {
        if (!shouldRefetch(isDebug)) return
        setupRemoteConfig(isDebug)
    }

    /**
     * The network just came back: fetch right away without waiting for a fetch started offline,
     * which may still be hanging. The first request after reconnecting often fails, so retry.
     */
    suspend fun refetchAfterReconnect(isDebug: Boolean) {
        repeat(RECONNECT_FETCH_ATTEMPTS) { attempt ->
            if (setupRemoteConfig(isDebug)) {
                _isReady.value = true
                return
            }
            if (attempt < RECONNECT_FETCH_ATTEMPTS - 1) delay(RECONNECT_RETRY_DELAY_MS)
        }
        _isReady.value = true
    }

    private fun shouldRefetch(isDebug: Boolean): Boolean {
        if (isDebug) return true
        if (lastFetchAt < 0L || !isLastFetchSuccess) return true
        return SystemClock.elapsedRealtime() - lastFetchAt > FETCH_INTERVAL_MS
    }

    /** @return true if the fetch went through, whether or not any value changed. */
    private suspend fun setupRemoteConfig(isDebug: Boolean): Boolean {
        val firebaseRemoteConfig = FirebaseRemoteConfig.getInstance()
        val configSettings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(if (isDebug) 0L else 3600L)
            .build()
        firebaseRemoteConfig.setConfigSettingsAsync(configSettings).await()
        val isSuccess = kotlin.runCatching {
            firebaseRemoteConfig.fetchAndActivate().await()
        }.onFailure { e ->
            if (e is CancellationException) throw e
        }.isSuccess
        lastFetchAt = SystemClock.elapsedRealtime()
        isLastFetchSuccess = isSuccess
        // Sync even when nothing was newly activated: a splash cancelled mid-fetch may have
        // activated values that never reached the local store.
        if (isSuccess) {
            sync(firebaseRemoteConfig)
        }
        return isSuccess
    }
}
