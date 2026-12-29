package com.ag.sampleadsfirstflow.base

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewbinding.ViewBinding
import com.ag.sampleadsfirstflow.ui.dialog.NoInternetDialog
import com.ag.sampleadsfirstflow.utils.Language
import com.ag.sampleadsfirstflow.utils.PreferenceHelper
import com.ag.sampleadsfirstflow.utils.extensions.hideSystemBar
import com.ag.sampleadsfirstflow.utils.extensions.setFullScreen
import com.ag.sampleadsfirstflow.utils.network.observeNetworkConnectivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import org.koin.android.ext.android.inject

abstract class BaseActivity<VB : ViewBinding> : AppCompatActivity() {
    private companion object {
        const val TIMER_SLICE_MS = 100L
    }

    private var noInternetDialog: NoInternetDialog? = null
    private val isNoInternetDialogShowing = MutableStateFlow(false)

    protected val preferenceHelper: PreferenceHelper by inject()
    protected lateinit var binding: VB
        private set

    protected abstract fun inflateBinding(layoutInflater: LayoutInflater): VB
    abstract fun updateUI(savedInstanceState: Bundle?)
    open fun isDisplayCutout(): Boolean = false

    open fun isApplyLanguage(): Boolean = true

    open fun loadAd() {}

    /** Called on create and whenever focus changes; screens that keep the status bar visible override it. */
    protected open fun applySystemBars() = window.hideSystemBar()

    /** Screens handling the connection themselves (splash, full-screen ads) override with false. */
    open val observeNoInternet: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = inflateBinding(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val insetTypes =
                if (!isDisplayCutout()) WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.systemBars()
                else WindowInsetsCompat.Type.systemBars()
            val systemBars = insets.getInsets(insetTypes)
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        window.setFullScreen()
        applySystemBars()
        updateUI(savedInstanceState)
        loadAd()
        if (observeNoInternet) setupNoInternetDialog()
    }

    override fun onDestroy() {
        noInternetDialog?.dismiss()
        noInternetDialog = null
        super.onDestroy()
    }

    /** Shows the dialog while offline and hides it once the connection is back. */
    private fun setupNoInternetDialog() {
        val dialog = NoInternetDialog(this) { isNoInternetDialogShowing.value = false }
        noInternetDialog = dialog
        observeNetworkConnectivity(
            onNetworkAvailable = {
                dialog.dismiss()
                isNoInternetDialogShowing.value = false
            },
            onNetworkLost = {
                if (!isFinishing && !isDestroyed) {
                    dialog.show()
                    isNoInternetDialogShowing.value = true
                }
            },
        )
    }

    /**
     * Like [delay], but the countdown is frozen while the no-internet dialog is on screen, so an
     * auto-next screen does not move on behind it.
     */
    suspend fun delayWhileOnline(timeMillis: Long) {
        var remaining = timeMillis
        while (remaining > 0) {
            isNoInternetDialogShowing.first { !it }
            val slice = minOf(TIMER_SLICE_MS, remaining)
            delay(slice)
            remaining -= slice
        }
        isNoInternetDialogShowing.first { !it }
    }

    override fun attachBaseContext(newBase: Context?) {
        if (!isApplyLanguage()) {
            super.attachBaseContext(newBase)
            return
        }

        newBase?.let {
            super.attachBaseContext(
                Language.changeLanguage(newBase, preferenceHelper.languageSelected)
            )
        } ?: run { super.attachBaseContext(newBase) }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        applySystemBars()
    }

    fun setViewInsets(view: View, isDisplayCutout: Boolean = false) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val insetTypes =
                if (!isDisplayCutout) WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.systemBars()
                else WindowInsetsCompat.Type.systemBars()
            val systemBars = insets.getInsets(insetTypes)
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}
