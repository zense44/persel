package com.parcelbox.app.data

import com.parcelbox.app.core.AutoCleanupPolicy
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.core.ParcelMerger
import com.parcelbox.app.core.ParcelSmsParser
import kotlinx.coroutines.flow.Flow

/**
 * 택배 저장소. Room DAO 위에서 중복 병합 · 수동 완료 · 자동 삭제 · 문자 일괄 등록을 담당한다.
 */
class ParcelRepository(private val dao: ParcelDao) {

    val parcels: Flow<List<ParcelEntity>> = dao.observeAll()

    suspend fun findById(id: Long): ParcelEntity? = dao.findById(id)

    suspend fun findByTracking(trackingNumber: String): ParcelEntity? =
        dao.findByTrackingNumber(trackingNumber)

    /** + 버튼 수동 추가. 같은 운송장번호가 있으면 병합한다. */
    suspend fun addManual(
        carrierId: String,
        rawTrackingNumber: String,
        itemName: String,
        customsNumber: String,
    ): UpsertOutcome {
        val carrier = CarrierCatalog.byId(carrierId)
        val tracking = CarrierCatalog.normalizeTrackingNumber(rawTrackingNumber)
        val parsed = ParsedParcel(
            carrierId = carrier.id,
            trackingNumber = tracking,
            itemName = itemName.trim(),
            status = ParcelStatus.REGISTERED,
            customsNumber = customsNumber.trim(),
            eventText = "직접 등록",
            rawText = "",
        )
        val now = System.currentTimeMillis()
        return upsertParsed(parsed, source = SOURCE_MANUAL, eventTime = now, now = now)
    }

    /**
     * 해석된 택배를 등록하거나 기존 항목과 병합한다.
     * [eventTime] 은 문자가 온 시각(또는 알림 시각). 배송완료 문자의 deliveredAt 판단에 쓰인다.
     */
    suspend fun upsertParsed(
        parsed: ParsedParcel,
        source: String,
        eventTime: Long,
        now: Long = System.currentTimeMillis(),
    ): UpsertOutcome {
        if (parsed.trackingNumber.isBlank()) return UpsertOutcome.UNCHANGED
        val existing = dao.findByTrackingNumber(parsed.trackingNumber)
        return if (existing == null) {
            dao.insert(ParcelMerger.createNew(parsed, source, eventTime, now))
            UpsertOutcome.ADDED
        } else {
            val (merged, outcome) = ParcelMerger.merge(existing, parsed, eventTime, now)
            if (outcome == UpsertOutcome.UPDATED) dao.update(merged)
            outcome
        }
    }

    /** 최근 문자 목록을 파싱해 일괄 등록한다. 같은 운송장은 자동으로 합쳐진다. */
    suspend fun importScannedSms(messages: List<ScannedSms>, now: Long = System.currentTimeMillis()): ImportSummary {
        var parsedCount = 0
        var added = 0
        var updated = 0
        var unchanged = 0
        // 오래된 문자부터 처리해 상태 진행이 자연스럽게 이어지게 한다.
        for (sms in messages.sortedBy { it.dateMillis }) {
            val parsed = ParcelSmsParser.parse(sms.body) ?: continue
            parsedCount++
            when (upsertParsed(parsed, source = SOURCE_SCAN, eventTime = sms.dateMillis, now = now)) {
                UpsertOutcome.ADDED -> added++
                UpsertOutcome.UPDATED -> updated++
                UpsertOutcome.UNCHANGED -> unchanged++
            }
        }
        return ImportSummary(parsed = parsedCount, added = added, updated = updated, unchanged = unchanged)
    }

    /** "배송 완료" 수동 표시. deliveredAt 을 지금 시각으로 기록한다. */
    suspend fun markDelivered(id: Long, now: Long = System.currentTimeMillis()): Boolean {
        val entity = dao.findById(id) ?: return false
        if (entity.parcelStatus == ParcelStatus.DELIVERED) return false
        dao.update(
            entity.copy(
                status = ParcelStatus.DELIVERED.name,
                lastEventText = "배송 완료 (직접 표시)",
                lastEventAt = now,
                deliveredAt = now,
                updatedAt = now,
            )
        )
        return true
    }

    /** 스마트택배 실시간 조회 결과를 반영한다. 상태는 뒤로 가지 않는다. */
    suspend fun applySnapshot(id: Long, snapshot: TrackingSnapshot, now: Long = System.currentTimeMillis()): Boolean {
        val entity = dao.findById(id) ?: return false
        val currentStatus = entity.parcelStatus
        val nextStatus = when {
            currentStatus == ParcelStatus.DELIVERED -> ParcelStatus.DELIVERED
            snapshot.status.step >= currentStatus.step -> snapshot.status
            else -> currentStatus
        }
        val deliveredAt = when {
            entity.deliveredAt != null -> entity.deliveredAt
            nextStatus == ParcelStatus.DELIVERED -> now
            else -> null
        }
        val eventText = snapshot.lastDescription.ifBlank { nextStatus.label }
        dao.update(
            entity.copy(
                status = nextStatus.name,
                lastEventText = eventText,
                lastEventAt = now,
                deliveredAt = deliveredAt,
                updatedAt = now,
            )
        )
        return true
    }

    suspend fun delete(id: Long): Boolean = dao.deleteById(id) > 0

    /** 완료 항목 전체 삭제. */
    suspend fun clearCompleted(): Int = dao.deleteByStatus(ParcelStatus.DELIVERED.name)

    /**
     * 자동 삭제 실행: 배송완료 다음 날 00:00 이 지난 항목을 지우고 지운 개수를 돌려준다.
     * 자동 삭제가 꺼져 있으면 아무것도 지우지 않는다.
     */
    suspend fun runAutoCleanup(
        autoCleanupEnabled: Boolean,
        now: Long = System.currentTimeMillis(),
    ): Int {
        if (!autoCleanupEnabled) return 0
        val completed = dao.listByStatus(ParcelStatus.DELIVERED.name)
        val dueIds = AutoCleanupPolicy.dueIds(completed, now, autoCleanupEnabled = true)
        if (dueIds.isEmpty()) return 0
        return dao.deleteByIds(dueIds)
    }

    companion object {
        const val SOURCE_MANUAL = "manual"
        const val SOURCE_SMS = "sms"
        const val SOURCE_SCAN = "scan"
        const val SOURCE_NOTIFICATION = "notification"
        const val SOURCE_API = "api"
    }
}
