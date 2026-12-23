package com.parcelbox.app.core

import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.data.ParcelStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class AutoCleanupPolicyTest {

    private val zone: ZoneId = ZoneId.of("Asia/Seoul")

    private fun kst(
        year: Int, month: Int, day: Int,
        hour: Int = 0, minute: Int = 0, second: Int = 0, nano: Int = 0,
    ): Long = LocalDateTime.of(year, month, day, hour, minute, second, nano)
        .atZone(zone).toInstant().toEpochMilli()

    private fun parcel(
        id: Long = 1L,
        status: ParcelStatus = ParcelStatus.DELIVERED,
        deliveredAt: Long? = null,
    ) = ParcelEntity(
        id = id,
        carrierId = CarrierCatalog.ID_CJ,
        trackingNumber = "123456789012",
        status = status.name,
        deliveredAt = deliveredAt,
    )

    @Test
    fun deliveredSameDayIsKept() {
        val deliveredAt = kst(2026, 12, 24, 14, 0)
        val now = kst(2026, 12, 24, 15, 30)
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, now, true))
    }

    @Test
    fun keptJustBeforeNextMidnight() {
        val deliveredAt = kst(2026, 12, 24, 14, 0)
        val now = kst(2026, 12, 24, 23, 59, 59, 999_000_000)
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, now, true))
    }

    @Test
    fun deletedExactlyAtNextMidnight() {
        val deliveredAt = kst(2026, 12, 24, 14, 0)
        val now = kst(2026, 12, 25, 0, 0, 0)
        assertTrue(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, now, true))
    }

    @Test
    fun deletedRightAfterNextMidnight() {
        val deliveredAt = kst(2026, 12, 24, 14, 0)
        val now = kst(2026, 12, 25, 0, 0, 1)
        assertTrue(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, now, true))
    }

    @Test
    fun deletedLaterOnNextDay() {
        val deliveredAt = kst(2026, 12, 24, 14, 0)
        val now = kst(2026, 12, 25, 15, 0)
        assertTrue(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, now, true))
    }

    @Test
    fun lateNightDeliveryStillDeletesNextMidnight() {
        val deliveredAt = kst(2026, 12, 24, 23, 59, 30)
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, kst(2026, 12, 24, 23, 59, 59), true))
        assertTrue(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, kst(2026, 12, 25, 0, 0, 0), true))
    }

    @Test
    fun deliveryAtMidnightDeletesTheFollowingMidnight() {
        val deliveredAt = kst(2026, 12, 25, 0, 0, 0)
        assertEquals(kst(2026, 12, 26, 0, 0, 0), AutoCleanupPolicy.deleteAfterMillis(deliveredAt))
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, kst(2026, 12, 25, 23, 59, 59), true))
        assertTrue(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, kst(2026, 12, 26, 0, 0, 0), true))
    }

    @Test
    fun autoCleanupOffKeepsOverdueParcel() {
        val deliveredAt = kst(2026, 12, 20, 10, 0)
        val now = kst(2026, 12, 28, 12, 0)
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, now, false))
    }

    @Test
    fun notDeliveredStatusIsNeverDeleted() {
        val deliveredAt = kst(2026, 12, 20, 10, 0)
        val now = kst(2026, 12, 28, 12, 0)
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.IN_TRANSIT, deliveredAt, now, true))
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.OUT_FOR_DELIVERY, deliveredAt, now, true))
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.REGISTERED, null, now, true))
    }

    @Test
    fun deliveredWithoutDeliveredAtIsKept() {
        val now = kst(2026, 12, 28, 12, 0)
        assertFalse(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, null, now, true))
    }

    @Test
    fun deliveredAtUsesSeoulTimeZoneNotUtc() {
        // 2026-12-24 14:00 KST = 2026-12-24 05:00 UTC → 삭제 시각은 2026-12-25 00:00 KST = 2026-12-24 15:00 UTC
        val deliveredAt = kst(2026, 12, 24, 14, 0)
        assertEquals(Instant.parse("2026-12-24T15:00:00Z").toEpochMilli(), AutoCleanupPolicy.deleteAfterMillis(deliveredAt))
        // UTC 로는 아직 24일 23:59 이지만 KST 로는 25일 08:59 → 삭제 대상
        val nowUtcLate = Instant.parse("2026-12-24T23:59:00Z").toEpochMilli()
        assertTrue(AutoCleanupPolicy.isDeleteDue(ParcelStatus.DELIVERED, deliveredAt, nowUtcLate, true))
    }

    @Test
    fun dueIdsFiltersOnlyDueDeliveredParcels() {
        val now = kst(2026, 12, 25, 0, 5)
        val parcels = listOf(
            parcel(id = 1L, status = ParcelStatus.DELIVERED, deliveredAt = kst(2026, 12, 24, 14, 0)), // due
            parcel(id = 2L, status = ParcelStatus.DELIVERED, deliveredAt = kst(2026, 12, 25, 0, 1)), // not due yet
            parcel(id = 3L, status = ParcelStatus.IN_TRANSIT, deliveredAt = null),
            parcel(id = 4L, status = ParcelStatus.DELIVERED, deliveredAt = kst(2026, 12, 22, 9, 0)),  // due
        )
        assertEquals(listOf(1L, 4L), AutoCleanupPolicy.dueIds(parcels, now, true))
        assertEquals(emptyList<Long>(), AutoCleanupPolicy.dueIds(parcels, now, false))
    }

    @Test
    fun badgeLabelShowsTomorrowThenD0() {
        val deliveredAt = kst(2026, 12, 24, 14, 0)
        assertEquals("삭제 예정: 내일 삭제", AutoCleanupPolicy.deleteBadgeLabel(deliveredAt, kst(2026, 12, 24, 15, 0)))
        assertEquals("삭제 예정: 내일 삭제", AutoCleanupPolicy.deleteBadgeLabel(deliveredAt, kst(2026, 12, 24, 23, 59)))
        assertEquals("삭제 예정: D-0", AutoCleanupPolicy.deleteBadgeLabel(deliveredAt, kst(2026, 12, 25, 0, 5)))
        assertEquals("삭제 예정: D-0", AutoCleanupPolicy.deleteBadgeLabel(deliveredAt, kst(2026, 12, 25, 18, 0)))
    }

    @Test
    fun millisUntilNextMidnightMatchesSeoulMidnight() {
        assertEquals(3_600_000L, AutoCleanupPolicy.millisUntilNextMidnight(kst(2026, 12, 24, 23, 0)))
        assertEquals(24L * 3_600_000L, AutoCleanupPolicy.millisUntilNextMidnight(kst(2026, 12, 24, 0, 0)))
        assertEquals(
            kst(2026, 12, 25, 0, 0),
            AutoCleanupPolicy.nextMidnight(kst(2026, 12, 24, 14, 0)),
        )
    }
}
