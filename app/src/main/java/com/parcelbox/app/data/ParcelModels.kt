package com.parcelbox.app.data

/** 택배 진행 상태. step 이 클수록 더 진행된 상태다. */
enum class ParcelStatus(val label: String, val step: Int) {
    REGISTERED("등록됨", 0),
    PICKED_UP("집하", 1),
    IN_TRANSIT("이동중", 2),
    CUSTOMS("통관중", 2),
    OUT_FOR_DELIVERY("배달출발", 3),
    DELIVERED("배송완료", 4);

    val isCompleted: Boolean get() = this == DELIVERED

    companion object {
        fun fromName(name: String): ParcelStatus =
            entries.firstOrNull { it.name == name } ?: REGISTERED
    }
}

/** 문자·알림·수동 입력에서 해석한 택배 정보 (저장 전 단계). */
data class ParsedParcel(
    val carrierId: String,
    val trackingNumber: String,
    val itemName: String = "",
    val status: ParcelStatus = ParcelStatus.REGISTERED,
    val customsNumber: String = "",
    val eventText: String = "",
    val rawText: String = "",
)

enum class UpsertOutcome { ADDED, UPDATED, UNCHANGED }

/** 최근 문자 일괄 스캔 결과. */
data class ImportSummary(
    val parsed: Int = 0,
    val added: Int = 0,
    val updated: Int = 0,
    val unchanged: Int = 0,
    val permissionDenied: Boolean = false,
)

/** 최근 문자 스캔에서 읽어 온 문자 한 통. */
data class ScannedSms(
    val body: String,
    val dateMillis: Long,
    val address: String = "",
)

/** 스마트택배 API 배송 이벤트 한 건. */
data class TrackingEvent(
    val time: String = "",
    val location: String = "",
    val description: String = "",
)

/** 스마트택배 API 조회 결과를 앱 상태로 정리한 스냅샷. */
data class TrackingSnapshot(
    val status: ParcelStatus,
    val complete: Boolean,
    val lastDescription: String,
    val lastLocation: String,
    val lastTime: String,
    val events: List<TrackingEvent>,
)

sealed class TrackingResult {
    data class Success(val snapshot: TrackingSnapshot) : TrackingResult()
    data class Failure(val message: String) : TrackingResult()
}
