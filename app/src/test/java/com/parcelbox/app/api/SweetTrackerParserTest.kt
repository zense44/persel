package com.parcelbox.app.api

import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.data.TrackingResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SweetTrackerParserTest {

    @Test
    fun parseSuccessWithDeliveredPackage() {
        val json = """
            {
              "status": true,
              "complete": true,
              "level": 3,
              "result": "Y",
              "trackingDetails": [
                {"time": "2026-12-24 14:02:00", "location": "서울 강남구", "description": "배송완료"},
                {"time": "2026-12-24 08:10:00", "location": "서울 강남구", "description": "배송출발"},
                {"time": "2026-12-23 19:40:00", "location": "서울 강남터미널", "description": "터미널 입고"}
              ]
            }
        """.trimIndent()
        val result = SweetTrackerParser.parse(json)
        assertTrue(result is TrackingResult.Success)
        val snapshot = (result as TrackingResult.Success).snapshot
        assertEquals(ParcelStatus.DELIVERED, snapshot.status)
        assertTrue(snapshot.complete)
        assertEquals(3, snapshot.events.size)
        assertEquals("배송완료", snapshot.lastDescription)
        assertEquals("2026-12-24 14:02:00", snapshot.lastTime)
    }

    @Test
    fun parseOutOfOrderDetailsPicksLatestTime() {
        val json = """
            {
              "status": true,
              "complete": false,
              "level": 2,
              "trackingDetails": [
                {"time": "2026-12-23 09:00:00", "location": "대전", "description": "집하"},
                {"time": "2026-12-24 07:30:00", "location": "서울", "description": "배송출발"}
              ]
            }
        """.trimIndent()
        val snapshot = (SweetTrackerParser.parse(json) as TrackingResult.Success).snapshot
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, snapshot.status)
        assertEquals("서울", snapshot.lastLocation)
        assertEquals("배송출발", snapshot.lastDescription)
    }

    @Test
    fun parseErrorResponseReturnsKoreanMessage() {
        val json = """{"status": false, "code": "101", "msg": "Invalid key"}"""
        val result = SweetTrackerParser.parse(json)
        assertTrue(result is TrackingResult.Failure)
        assertTrue((result as TrackingResult.Failure).message.contains("API 키"))
    }

    @Test
    fun parseInvalidJsonReturnsFailure() {
        val result = SweetTrackerParser.parse("<html>502 Bad Gateway</html>")
        assertTrue(result is TrackingResult.Failure)
    }

    @Test
    fun parseEmptyDetailsShowsRegistered() {
        val json = """{"status": true, "complete": false, "level": 0, "result": "N", "trackingDetails": []}"""
        val snapshot = (SweetTrackerParser.parse(json) as TrackingResult.Success).snapshot
        assertEquals(ParcelStatus.REGISTERED, snapshot.status)
        assertEquals(0, snapshot.events.size)
        assertEquals("", snapshot.lastDescription)
    }

    @Test
    fun mapStatusCoversLevelsAndDescriptions() {
        assertEquals(ParcelStatus.DELIVERED, SweetTrackerParser.mapStatus(true, 3, "Y", listOf("배송완료")))
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, SweetTrackerParser.mapStatus(false, 2, "Y", listOf("배달출발")))
        assertEquals(ParcelStatus.CUSTOMS, SweetTrackerParser.mapStatus(false, 2, "Y", listOf("통관 진행중")))
        assertEquals(ParcelStatus.PICKED_UP, SweetTrackerParser.mapStatus(false, 1, "Y", listOf("집하")))
        assertEquals(ParcelStatus.PICKED_UP, SweetTrackerParser.mapStatus(false, 1, "Y", emptyList()))
        assertEquals(ParcelStatus.IN_TRANSIT, SweetTrackerParser.mapStatus(false, 2, "Y", listOf("간선 상차")))
        assertEquals(ParcelStatus.REGISTERED, SweetTrackerParser.mapStatus(false, 0, "N", emptyList()))
    }
}
