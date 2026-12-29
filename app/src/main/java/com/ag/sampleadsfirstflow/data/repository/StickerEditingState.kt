package com.ag.sampleadsfirstflow.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** true khi màn Stickers đang mở: sticker thật trên màn hình tạm ẩn để không chồng lên sticker đang chỉnh. */
class StickerEditingState {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    fun set(active: Boolean) {
        _active.value = active
    }
}
