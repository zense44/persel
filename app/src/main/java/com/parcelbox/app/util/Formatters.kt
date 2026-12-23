package com.parcelbox.app.util

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** 화면 표시용 날짜·운송장번호 포맷터 (Asia/Seoul 기준). */
object Formatters {
    val ZONE: ZoneId = ZoneId.of("Asia/Seoul")

    /** 숫자 운송장번호를 4자리씩 끊어 읽기 쉽게 표시한다. (123456789012 → 1234-5678-9012) */
    fun formatTracking(tracking: String): String {
        val cleaned = tracking.trim().uppercase()
        if (cleaned.isEmpty()) return ""
        if (!cleaned.all { it.isDigit() }) return cleaned
        if (cleaned.length <= 4) return cleaned
        return cleaned.chunked(4).joinToString("-")
    }

    /** "오늘 14:20" / "어제 09:10" / "12월 23일 14:20" / "2025년 12월 23일 14:20" */
    fun formatDateTime(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return ""
        val dt = Instant.ofEpochMilli(epochMillis).atZone(ZONE)
        val today = Instant.ofEpochMilli(now).atZone(ZONE).toLocalDate()
        val date = dt.toLocalDate()
        val hm = String.format(Locale.US, "%02d:%02d", dt.hour, dt.minute)
        return when (date) {
            today -> "오늘 $hm"
            today.minusDays(1) -> "어제 $hm"
            else -> if (date.year == today.year) {
                "${date.monthValue}월 ${date.dayOfMonth}일 $hm"
            } else {
                "${date.year}년 ${date.monthValue}월 ${date.dayOfMonth}일 $hm"
            }
        }
    }

    /** 2026.12.24 14:20 */
    fun formatDateTimeFull(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        val dt = Instant.ofEpochMilli(epochMillis).atZone(ZONE)
        return String.format(
            Locale.US,
            "%04d.%02d.%02d %02d:%02d",
            dt.year, dt.monthValue, dt.dayOfMonth, dt.hour, dt.minute,
        )
    }
}
