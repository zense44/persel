package com.parcelbox.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/** 시스템 클립보드에 복사 (운송장번호 원터치 복사). */
fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}
