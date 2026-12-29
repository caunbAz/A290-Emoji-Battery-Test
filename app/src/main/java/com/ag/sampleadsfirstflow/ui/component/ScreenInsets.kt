package com.ag.sampleadsfirstflow.ui.component

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Khoảng trống phía trên của mọi màn: chừa chỗ cho status bar thật hoặc status bar giả đang đè lên nó. */
val LocalTopInset = compositionLocalOf<Dp> { 0.dp }
