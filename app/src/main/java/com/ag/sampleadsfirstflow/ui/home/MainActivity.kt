package com.ag.sampleadsfirstflow.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ads.control.admob.AppOpenManager
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityMainBinding
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.az.inappupdate.AppUpdate
import com.ag.sampleadsfirstflow.utils.permission.AccessibilityPermissionManager
import com.az.inappupdate.AppUpdateManager
import org.koin.android.ext.android.inject

class MainActivity : BaseActivity<ActivityMainBinding>() {
    private var isCheckedUpdate = false
    private var askNotification by mutableStateOf(false)
    private val notificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean -> }

    private val permissionManager: AccessibilityPermissionManager by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (preferenceHelper.isUfo()) {
            Analytics.track("ufo_home")
        }
    }

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityMainBinding {
        return ActivityMainBinding.inflate(layoutInflater)
    }

    /** Màn Compose tự chừa chỗ cho status bar nên chỉ đệm các cạnh còn lại. */
    override fun updateUI(savedInstanceState: Bundle?) {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, 0, bars.right, bars.bottom)
            insets
        }
        binding.composeView.setContent {
            MainApp(
                askNotification = askNotification,
                onNotificationResult = { accepted ->
                    askNotification = false
                    if (accepted) launchNotificationPermission()
                },
            )
        }
        checkUpdate()
        // Recreate (đổi ngôn ngữ, xoay màn) thì không hỏi lại.
        if (savedInstanceState == null) requestNotificationPermission()
    }

    /** Status bar thật vẫn hiện: status bar giả vẽ đè lên nó, và tắt đi thì user vẫn xem được giờ, pin. */
    override fun applySystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            isAppearanceLightStatusBars = true
            show(WindowInsetsCompat.Type.statusBars())
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }

    /** Lần đầu hỏi thẳng bằng dialog hệ thống; đã từ chối một lần thì giải thích trước. */
    @SuppressLint("InlinedApi")
    private fun requestNotificationPermission() {
        if (isNotificationGranted()) return
        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) askNotification = true
        else launchNotificationPermission()
    }

    @SuppressLint("InlinedApi")
    private fun launchNotificationPermission() {
        AppOpenManager.getInstance().disableAdResumeByClickAction()
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AppUpdate.REQ_CODE_VERSION_UPDATE) {
            when {
                resultCode == Activity.RESULT_OK -> {
                    AppOpenManager.getInstance().disableAppResume()
                }

                AppUpdateManager.getInstance(this)
                    .getStyleUpdate() == AppUpdateManager.STYLE_FORCE_UPDATE
                    -> {
                    AppOpenManager.getInstance().disableAppResume()
                }

                remoteAds.appOpenAdConfig.enable -> {
                    AppOpenManager.getInstance().enableAppResume()
                }
            }
            AppUpdateManager.getInstance(this).onCheckResultUpdate(requestCode, resultCode) {
                if (it) {
                    AppOpenManager.getInstance().disableAppResume()
                }
            }
        }
    }

    private fun checkUpdate() {
        if (!isCheckedUpdate) {
            isCheckedUpdate = true
            AppUpdateManager.getInstance(this).checkUpdateApp(this) {
                if (it) {
                    AppOpenManager.getInstance().disableAppResume()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionManager.refresh()
        AppUpdateManager.getInstance(this).checkNewAppVersionState(this)
    }

    private fun isNotificationGranted(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }

        return true
    }

}
