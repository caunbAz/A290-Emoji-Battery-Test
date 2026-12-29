package com.ag.sampleadsfirstflow.notification.lockscreen

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityNotifyLockScreenBinding
import com.ag.sampleadsfirstflow.notification.model.listReminder
import com.ag.sampleadsfirstflow.ui.splash.SplashActivity

class NotifyLockScreenActivity: BaseActivity<ActivityNotifyLockScreenBinding>() {

    override val observeNoInternet = false

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityNotifyLockScreenBinding {
        return ActivityNotifyLockScreenBinding.inflate(layoutInflater)
    }

    override fun updateUI(savedInstanceState: Bundle?) {
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        turnScreenOnAndKeyguardOff()
        initListener()
        val reminderModel = listReminder.random()
        binding.imgThumb.setImageResource(reminderModel.image)
        binding.tvTitle.setText(reminderModel.title)
        binding.btnTryThis.setText(reminderModel.cta)
    }

    private fun initListener() {
        binding.imgClose.setOnClickListener {
            finish()
        }
        binding.btnTryThis.setOnClickListener {
            openApp()
        }
        binding.viewContainer.setOnClickListener {
            openApp()
        }
    }

    private fun openApp() {
        val intent = Intent(this, SplashActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
        finish()
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        turnScreenOffAndKeyguardOn()
    }
}

// Screen and keyguard extensions
fun Activity.turnScreenOffAndKeyguardOn() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        setShowWhenLocked(false)
        setTurnScreenOn(false)
    } else {
        window.clearFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    or WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }
}
fun Activity.turnScreenOnAndKeyguardOff() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        setShowWhenLocked(true)
        setTurnScreenOn(true)
    } else {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    or WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }

    with(getSystemService(AppCompatActivity.KEYGUARD_SERVICE) as KeyguardManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requestDismissKeyguard(this@turnScreenOnAndKeyguardOff, null)
        }
    }
}
