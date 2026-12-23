package com.parcelbox.app.api

import com.parcelbox.app.core.Carrier
import com.parcelbox.app.data.TrackingResult
import com.parcelbox.app.util.MiniJson
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * 스마트택배(SweetTracker) 실시간 배송 조회 클라이언트.
 *
 * API 문서(v2) 안내대로 키가 URL 에 노출되지 않도록 JSON 본문 POST 로 보낸다.
 * t_code 는 CarrierCatalog 의 sweetTrackerCode (CJ 04, 한진 05, 롯데 08, …).
 */
class SweetTrackerClient {

    fun fetch(apiKey: String, carrier: Carrier, trackingNumber: String): TrackingResult {
        val key = apiKey.trim()
        if (key.isEmpty()) {
            return TrackingResult.Failure("설정에서 스마트택배 API 키를 먼저 입력해 주세요.")
        }
        val code = carrier.sweetTrackerCode
            ?: return TrackingResult.Failure("${carrier.name}은(는) 스마트택배 실시간 조회를 지원하지 않아요. 공식 페이지에서 확인해 주세요.")

        val payload = MiniJson.stringify(
            mapOf(
                "t_key" to key,
                "t_code" to code,
                "t_invoice" to trackingNumber,
            )
        )

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 8_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val httpCode = connection.responseCode
            val stream = if (httpCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (body.isBlank()) {
                TrackingResult.Failure("스마트택배 서버 응답이 비어 있어요. (HTTP $httpCode)")
            } else {
                SweetTrackerParser.parse(body)
            }
        } catch (e: IOException) {
            TrackingResult.Failure("네트워크 연결을 확인해 주세요.")
        } catch (e: Exception) {
            TrackingResult.Failure("실시간 조회 중 문제가 생겼어요.")
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val ENDPOINT = "https://info.sweettracker.co.kr/api/v1/trackingInfo"
    }
}
