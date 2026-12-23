package com.parcelbox.app.api

import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.data.TrackingEvent
import com.parcelbox.app.data.TrackingResult
import com.parcelbox.app.data.TrackingSnapshot
import com.parcelbox.app.util.MiniJson
import com.parcelbox.app.util.jsonArray
import com.parcelbox.app.util.jsonBool
import com.parcelbox.app.util.jsonInt
import com.parcelbox.app.util.jsonString

/**
 * 스마트택배(SweetTracker) `/api/v1/trackingInfo` JSON 응답 파서.
 *
 * 응답 예: {"status":true,"complete":true,"level":3,"result":"Y",
 *          "trackingDetails":[{"time":"2026-12-24 14:02:00","location":"...","description":"배송완료"}]}
 * 오류 예: {"status":false,"code":"101","msg":"..."}
 */
object SweetTrackerParser {

    fun parse(raw: String): TrackingResult {
        val root = MiniJson.parseOrNull(raw) as? Map<*, *>
            ?: return TrackingResult.Failure("스마트택배 응답을 읽지 못했어요.")

        if (!root.jsonBool("status", false)) {
            return TrackingResult.Failure(errorMessage(root))
        }

        val events = (root.jsonArray("trackingDetails") ?: emptyList<Any?>()).mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            TrackingEvent(
                time = map.jsonString("time"),
                location = map.jsonString("location"),
                description = map.jsonString("description"),
            )
        }

        // 응답 순서가 보장되지 않아도 가장 늦은 시각의 이벤트를 최근 이벤트로 고른다.
        val latest = events.maxByOrNull { it.time } ?: events.firstOrNull()
        val complete = root.jsonBool("complete", false)
        val level = root.jsonInt("level", 0)
        val result = root.jsonString("result")

        val snapshot = TrackingSnapshot(
            status = mapStatus(complete, level, result, events.map { it.description }),
            complete = complete,
            lastDescription = latest?.description.orEmpty(),
            lastLocation = latest?.location.orEmpty(),
            lastTime = latest?.time.orEmpty(),
            events = events,
        )
        return TrackingResult.Success(snapshot)
    }

    fun errorMessage(root: Map<*, *>): String = when (root.jsonString("code")) {
        "101" -> "스마트택배 API 키가 올바르지 않아요."
        "102" -> "스마트택배 API 키가 만료됐어요."
        "103" -> "스마트택배 API 사용량을 초과했어요."
        "104" -> "운송장번호 또는 택배사 정보가 올바르지 않아요."
        "105" -> "같은 운송장의 하루 조회 한도를 넘었어요. 내일 다시 시도해 주세요."
        else -> root.jsonString("msg").ifBlank { "스마트택배 조회에 실패했어요." }
    }

    fun mapStatus(
        complete: Boolean,
        level: Int,
        result: String,
        descriptions: List<String>,
    ): ParcelStatus {
        val joined = descriptions.joinToString(" ")
        return when {
            complete -> ParcelStatus.DELIVERED
            joined.contains("배송완료") || joined.contains("배달완료") || result.contains("배송완료") ->
                ParcelStatus.DELIVERED
            joined.contains("배송출발") || joined.contains("배달출발") -> ParcelStatus.OUT_FOR_DELIVERY
            joined.contains("통관") -> ParcelStatus.CUSTOMS
            joined.contains("집하") || joined.contains("입고") || joined.contains("접수") ->
                ParcelStatus.PICKED_UP
            descriptions.isNotEmpty() -> ParcelStatus.IN_TRANSIT
            level == 1 -> ParcelStatus.PICKED_UP
            else -> ParcelStatus.REGISTERED
        }
    }
}
