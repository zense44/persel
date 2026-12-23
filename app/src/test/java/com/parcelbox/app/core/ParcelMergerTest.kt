package com.parcelbox.app.core

import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.data.ParsedParcel
import com.parcelbox.app.data.UpsertOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParcelMergerTest {

    private fun parsed(
        carrierId: String = CarrierCatalog.ID_CJ,
        tracking: String = "123456789012",
        itemName: String = "",
        status: ParcelStatus = ParcelStatus.IN_TRANSIT,
        customsNumber: String = "",
    ) = ParsedParcel(
        carrierId = carrierId,
        trackingNumber = tracking,
        itemName = itemName,
        status = status,
        customsNumber = customsNumber,
        eventText = status.label,
    )

    private fun entity(
        carrierId: String = CarrierCatalog.ID_CJ,
        itemName: String = "",
        status: ParcelStatus = ParcelStatus.IN_TRANSIT,
        deliveredAt: Long? = null,
        lastEventAt: Long = 1_000L,
        lastEventText: String = status.label,
    ) = ParcelEntity(
        id = 1L,
        carrierId = carrierId,
        trackingNumber = "123456789012",
        itemName = itemName,
        status = status.name,
        lastEventText = lastEventText,
        lastEventAt = lastEventAt,
        deliveredAt = deliveredAt,
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )

    @Test
    fun createNewDeliveredRecordsDeliveredAtAsEventTime() {
        val created = ParcelMerger.createNew(
            parsed = parsed(itemName = "무선이어폰", status = ParcelStatus.DELIVERED),
            source = "sms",
            eventTime = 5_000L,
            now = 6_000L,
        )
        assertEquals(ParcelStatus.DELIVERED.name, created.status)
        assertEquals(5_000L, created.deliveredAt)
        assertEquals("무선이어폰", created.itemName)
        assertEquals(6_000L, created.createdAt)
    }

    @Test
    fun createNewInTransitHasNoDeliveredAt() {
        val created = ParcelMerger.createNew(
            parsed = parsed(status = ParcelStatus.IN_TRANSIT),
            source = "sms",
            eventTime = 5_000L,
            now = 6_000L,
        )
        assertEquals(ParcelStatus.IN_TRANSIT.name, created.status)
        assertNull(created.deliveredAt)
    }

    @Test
    fun mergeOlderTransitDoesNotRegressDelivered() {
        val existing = entity(status = ParcelStatus.DELIVERED, deliveredAt = 4_000L, lastEventAt = 4_000L)
        val (merged, outcome) = ParcelMerger.merge(
            existing = existing,
            parsed = parsed(status = ParcelStatus.IN_TRANSIT),
            eventTime = 2_000L,
            now = 9_000L,
        )
        assertEquals(ParcelStatus.DELIVERED.name, merged.status)
        assertEquals(4_000L, merged.deliveredAt)
        assertEquals(4_000L, merged.lastEventAt)
        assertEquals(UpsertOutcome.UNCHANGED, outcome)
    }

    @Test
    fun mergeIncomingDeliveredSetsStatusAndDeliveredAt() {
        val existing = entity(status = ParcelStatus.OUT_FOR_DELIVERY, lastEventAt = 2_000L)
        val (merged, outcome) = ParcelMerger.merge(
            existing = existing,
            parsed = parsed(status = ParcelStatus.DELIVERED),
            eventTime = 8_000L,
            now = 9_000L,
        )
        assertEquals(ParcelStatus.DELIVERED.name, merged.status)
        assertEquals(8_000L, merged.deliveredAt)
        assertEquals(8_000L, merged.lastEventAt)
        assertEquals("배송완료", merged.lastEventText)
        assertEquals(UpsertOutcome.UPDATED, outcome)
    }

    @Test
    fun mergeOutOfOrderOlderStatusIsIgnored() {
        val existing = entity(
            status = ParcelStatus.PICKED_UP,
            lastEventAt = 2_000L,
            lastEventText = "집하",
        )
        val (merged, outcome) = ParcelMerger.merge(
            existing = existing,
            parsed = parsed(status = ParcelStatus.REGISTERED),
            eventTime = 1_000L,
            now = 9_000L,
        )
        assertEquals(ParcelStatus.PICKED_UP.name, merged.status)
        assertEquals("집하", merged.lastEventText)
        assertEquals(2_000L, merged.lastEventAt)
        assertEquals(UpsertOutcome.UNCHANGED, outcome)
    }

    @Test
    fun mergeFillsBlankItemNameAndUpgradesOtherCarrier() {
        val existing = entity(
            carrierId = CarrierCatalog.ID_OTHER,
            itemName = "",
            status = ParcelStatus.IN_TRANSIT,
        )
        val (merged, outcome) = ParcelMerger.merge(
            existing = existing,
            parsed = parsed(carrierId = CarrierCatalog.ID_CJ, itemName = "무선마우스", status = ParcelStatus.IN_TRANSIT),
            eventTime = 3_000L,
            now = 9_000L,
        )
        assertEquals(CarrierCatalog.ID_CJ, merged.carrierId)
        assertEquals("무선마우스", merged.itemName)
        assertEquals(3_000L, merged.lastEventAt)
        assertEquals(UpsertOutcome.UPDATED, outcome)
    }

    @Test
    fun mergeDoesNotOverwriteExistingItemNameOrCarrier() {
        val existing = entity(
            carrierId = CarrierCatalog.ID_HANJIN,
            itemName = "생수 2박스",
            status = ParcelStatus.IN_TRANSIT,
        )
        val (merged, _) = ParcelMerger.merge(
            existing = existing,
            parsed = parsed(carrierId = CarrierCatalog.ID_CJ, itemName = "다른 이름", status = ParcelStatus.OUT_FOR_DELIVERY),
            eventTime = 3_000L,
            now = 9_000L,
        )
        assertEquals(CarrierCatalog.ID_HANJIN, merged.carrierId)
        assertEquals("생수 2박스", merged.itemName)
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY.name, merged.status)
    }

    @Test
    fun mergeIdenticalMessageReturnsUnchanged() {
        val p = parsed(itemName = "무선이어폰", status = ParcelStatus.IN_TRANSIT)
        val existing = ParcelMerger.createNew(p, source = "sms", eventTime = 1_000L, now = 2_000L)
        val (merged, outcome) = ParcelMerger.merge(
            existing = existing,
            parsed = p,
            eventTime = 1_000L,
            now = 5_000L,
        )
        assertEquals(UpsertOutcome.UNCHANGED, outcome)
        assertEquals(existing.updatedAt, merged.updatedAt)
    }
}
