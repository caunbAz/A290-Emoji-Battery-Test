package com.ag.sampleadsfirstflow.ui.dialog

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.view.Window
import androidx.core.graphics.drawable.toDrawable
import com.ads.control.admob.AppOpenManager
import com.ag.sampleadsfirstflow.databinding.DialogNoInternetBinding
import com.ag.sampleadsfirstflow.utils.extensions.hideSystemBar
import com.ag.sampleadsfirstflow.utils.network.openWifiSettings

/**
 * Blocking "no internet" dialog. Touching outside does nothing; back calls [onDismiss].
 * The owner shows and hides it as the connection changes.
 */
class NoInternetDialog(
    private val activity: Activity,
    onDismiss: () -> Unit,
) : Dialog(activity) {

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCanceledOnTouchOutside(false)
        setOnCancelListener { onDismiss() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = DialogNoInternetBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        binding.btnGoToSettings.setOnClickListener {
            // Coming back from Settings must not trigger the App Open resume ad.
            AppOpenManager.getInstance().disableAdResumeByClickAction()
            activity.openWifiSettings()
        }
    }

    override fun onStart() {
        super.onStart()
        window?.hideSystemBar()
    }
}
