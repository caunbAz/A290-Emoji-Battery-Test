package com.ag.sampleadsfirstflow.service.statusbar

import android.media.AudioManager
import androidx.annotation.DrawableRes
import com.ag.sampleadsfirstflow.R

/** Icon chuông hiện khi máy ở chế độ rung hoặc im lặng (design chỉ có một icon); bình thường → null (ẩn). */
@DrawableRes
fun ringerIconRes(ringerMode: Int): Int? = when (ringerMode) {
    AudioManager.RINGER_MODE_VIBRATE, AudioManager.RINGER_MODE_SILENT -> R.drawable.ic_status_ringer
    else -> null
}

/** Chữ loại mạng chỉ hiện khi không bật máy bay và mạng mặc định đang là cellular. */
fun isDataTypeVisible(airplane: Boolean, cellular: Boolean): Boolean = !airplane && cellular
