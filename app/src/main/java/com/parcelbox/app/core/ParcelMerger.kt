package com.parcelbox.app.core

import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.data.ParsedParcel
import com.parcelbox.app.data.UpsertOutcome
import com.parcelbox.app.data.parcelStatus

/**
 * 같은 운송장번호로 들어온 문자·알림·API 결과를 기존 항목과 병합한다.
 *
 * - 상태는 뒤로 가지 않는다 (배송완료 → 이동중 같은 역행 방지)
 * - 배송완료가 처음 확인된 시점을 deliveredAt 으로 기록한다
 * - 비어 있던 품목명·화물관리번호를 채우고, 택배사 미확인이면 실제 택배사로 바꾼다
 */
object ParcelMerger {

    fun createNew(
        parsed: ParsedParcel,
        source: String,
        eventTime: Long,
        now: Long,
    ): ParcelEntity {
        val status = parsed.status
        return ParcelEntity(
            carrierId = parsed.carrierId,
            trackingNumber = parsed.trackingNumber,
            itemName = parsed.itemName.trim(),
            status = status.name,
            lastEventText = parsed.eventText.ifBlank { status.label },
            lastEventAt = eventTime,
            deliveredAt = if (status == ParcelStatus.DELIVERED) eventTime else null,
            customsNumber = parsed.customsNumber.trim(),
            source = source,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun merge(
        existing: ParcelEntity,
        parsed: ParsedParcel,
        eventTime: Long,
        now: Long,
    ): Pair<ParcelEntity, UpsertOutcome> {
        val existingStatus = existing.parcelStatus
        val existingDelivered = existingStatus == ParcelStatus.DELIVERED
        var changed = false

        val newStatus: ParcelStatus = when {
            existingDelivered -> ParcelStatus.DELIVERED
            parsed.status.step >= existingStatus.step -> parsed.status
            else -> existingStatus
        }
        if (newStatus != existingStatus) changed = true

        var deliveredAt = existing.deliveredAt
        if (newStatus == ParcelStatus.DELIVERED && deliveredAt == null) {
            deliveredAt = if (parsed.status == ParcelStatus.DELIVERED) eventTime else now
            changed = true
        }
        if (deliveredAt != existing.deliveredAt) changed = true

        val lastEventAt = maxOf(existing.lastEventAt, eventTime)
        if (lastEventAt != existing.lastEventAt) changed = true

        val incomingText = parsed.eventText.ifBlank { parsed.status.label }
        val lastEventText = if (parsed.status.step >= existingStatus.step || existing.lastEventText.isBlank()) {
            incomingText
        } else {
            existing.lastEventText
        }
        if (lastEventText != existing.lastEventText) changed = true

        val itemName = existing.itemName.ifBlank { parsed.itemName.trim() }
        if (itemName != existing.itemName) changed = true

        val customsNumber = existing.customsNumber.ifBlank { parsed.customsNumber.trim() }
        if (customsNumber != existing.customsNumber) changed = true

        val carrierId = if (existing.carrierId == CarrierCatalog.ID_OTHER &&
            parsed.carrierId != CarrierCatalog.ID_OTHER
        ) {
            parsed.carrierId
        } else {
            existing.carrierId
        }
        if (carrierId != existing.carrierId) changed = true

        val merged = existing.copy(
            carrierId = carrierId,
            itemName = itemName,
            status = newStatus.name,
            lastEventText = lastEventText,
            lastEventAt = lastEventAt,
            deliveredAt = deliveredAt,
            customsNumber = customsNumber,
            updatedAt = if (changed) now else existing.updatedAt,
        )
        return merged to if (changed) UpsertOutcome.UPDATED else UpsertOutcome.UNCHANGED
    }
}
