package com.parcelbox.app.core

import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.data.parcelStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 배송 완료 다음 날 자동 삭제 정책 (순수 Kotlin, Asia/Seoul 기준).
 *
 * 규칙: `status == DELIVERED` 이고 자동 삭제가 켜져 있을 때,
 * `deliveredAt` 의 Asia/Seoul 날짜 **다음 날 00:00** 부터 삭제 대상.
 * 예) 2026-12-24 14:00 완료 → 2026-12-25 00:00:00 KST 부터 삭제.
 */
object AutoCleanupPolicy {

    val ZONE: ZoneId = ZoneId.of("Asia/Seoul")

    fun toLocalDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZONE).toLocalDate()

    /** 배송 완료일 다음 날 00:00 (Asia/Seoul) */
    fun deleteAfter(deliveredAt: Long): Instant =
        toLocalDate(deliveredAt).plusDays(1).atStartOfDay(ZONE).toInstant()

    fun deleteAfterMillis(deliveredAt: Long): Long = deleteAfter(deliveredAt).toEpochMilli()

    fun isDeleteDue(
        status: ParcelStatus,
        deliveredAt: Long?,
        now: Long,
        autoCleanupEnabled: Boolean,
    ): Boolean {
        if (!autoCleanupEnabled) return false
        if (status != ParcelStatus.DELIVERED) return false
        if (deliveredAt == null) return false
        return !Instant.ofEpochMilli(now).isBefore(deleteAfter(deliveredAt))
    }

    fun isDue(entity: ParcelEntity, now: Long, autoCleanupEnabled: Boolean): Boolean =
        isDeleteDue(entity.parcelStatus, entity.deliveredAt, now, autoCleanupEnabled)

    fun dueIds(parcels: List<ParcelEntity>, now: Long, autoCleanupEnabled: Boolean): List<Long> =
        parcels.filter { isDue(it, now, autoCleanupEnabled) }.map { it.id }

    /**
     * 완료 카드에 붙일 배지 문구.
     * - 완료 당일: "삭제 예정: 내일 삭제"
     * - 삭제일 당일: "삭제 예정: D-0"
     * - 그 외: "삭제 예정: D-N"
     */
    fun deleteBadgeLabel(deliveredAt: Long, now: Long): String {
        val today = toLocalDate(now)
        val deleteDate = toLocalDate(deliveredAt).plusDays(1)
        val days = ChronoUnit.DAYS.between(today, deleteDate)
        return when {
            days <= 0L -> "삭제 예정: D-0"
            days == 1L -> "삭제 예정: 내일 삭제"
            else -> "삭제 예정: D-$days"
        }
    }

    /** 다음 자정(Asia/Seoul)까지 남은 밀리초. WorkManager 첫 실행 지연에 쓴다. */
    fun millisUntilNextMidnight(now: Long): Long =
        (nextMidnight(now) - now).coerceAtLeast(0L)

    fun nextMidnight(now: Long): Long =
        toLocalDate(now).plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli()
}
