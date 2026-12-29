package com.ag.sampleadsfirstflow.utils.extensions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.ads.control.admob.AppOpenManager
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.utils.permission.accessibilitySettingsIntent

/** Mở app khác; trả false nếu máy không có app xử lý. Quay lại app thì không hiện App Open resume. */
private fun Context.startExternal(intent: Intent): Boolean = try {
    AppOpenManager.getInstance().disableAdResumeByClickAction()
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}

/** Mở URL khai báo trong strings.xml; URL chưa điền thì không làm gì. */
fun Context.openUrl(@StringRes urlRes: Int) {
    val url = getString(urlRes)
    if (url.isNotBlank()) startExternal(Intent(Intent.ACTION_VIEW, url.toUri()))
}

fun Context.shareApp() {
    val link = getString(R.string.url_play_store, packageName)
    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_message, link))
    startExternal(Intent.createChooser(intent, getString(R.string.share_app)))
}

/** Mở trang app trên Google Play (app Play, không có thì trình duyệt). */
fun Context.rateApp() {
    val opened = startExternal(Intent(Intent.ACTION_VIEW, getString(R.string.uri_play_store, packageName).toUri()))
    if (!opened) startExternal(Intent(Intent.ACTION_VIEW, getString(R.string.url_play_store, packageName).toUri()))
}

/** Soạn mail góp ý tới `email_feedback`; email chưa điền thì không làm gì. */
fun Context.composeFeedbackEmail() {
    val email = getString(R.string.email_feedback)
    if (email.isBlank()) return
    startExternal(
        Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.feedback_subject)),
    )
}

/** Mở Settings › Accessibility; trả false nếu máy không mở được. */
fun Context.openAccessibilitySettings(): Boolean = startExternal(accessibilitySettingsIntent(this))
