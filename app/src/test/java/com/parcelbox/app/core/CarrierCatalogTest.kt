package com.parcelbox.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarrierCatalogTest {

    @Test
    fun catalogContainsAllRequiredCarriers() {
        val ids = CarrierCatalog.all.map { it.id }.toSet()
        assertEquals(13, CarrierCatalog.all.size)
        assertTrue(
            ids.containsAll(
                setOf(
                    CarrierCatalog.ID_CJ, CarrierCatalog.ID_HANJIN, CarrierCatalog.ID_LOTTE,
                    CarrierCatalog.ID_ROSEN, CarrierCatalog.ID_EPOST, CarrierCatalog.ID_CU,
                    CarrierCatalog.ID_GS25, CarrierCatalog.ID_KD, CarrierCatalog.ID_DAESIN,
                    CarrierCatalog.ID_DHL, CarrierCatalog.ID_FEDEX, CarrierCatalog.ID_UPS,
                    CarrierCatalog.ID_UNIPASS,
                )
            )
        )
        assertEquals("CJ대한통운", CarrierCatalog.cj.name)
        assertEquals("한진택배", CarrierCatalog.hanjin.name)
        assertEquals("롯데택배", CarrierCatalog.lotte.name)
        assertEquals("로젠택배", CarrierCatalog.rosen.name)
        assertEquals("우체국택배", CarrierCatalog.epost.name)
        assertEquals("CU편의점택배", CarrierCatalog.cu.name)
        assertEquals("GS25편의점택배", CarrierCatalog.gs25.name)
        assertEquals("경동택배", CarrierCatalog.kd.name)
        assertEquals("대신택배", CarrierCatalog.daesin.name)
        assertEquals("DHL", CarrierCatalog.dhl.name)
        assertEquals("FedEx", CarrierCatalog.fedex.name)
        assertEquals("UPS", CarrierCatalog.ups.name)
        assertTrue(CarrierCatalog.unipass.name.contains("유니패스"))
    }

    @Test
    fun detectByKeywordFindsKoreanCarriers() {
        assertEquals(CarrierCatalog.ID_CJ, CarrierCatalog.detectByKeyword("[CJ대한통운] 고객님의 상품이 배송완료 되었습니다.")?.id)
        assertEquals(CarrierCatalog.ID_HANJIN, CarrierCatalog.detectByKeyword("한진택배 배송 안내")?.id)
        assertEquals(CarrierCatalog.ID_LOTTE, CarrierCatalog.detectByKeyword("롯데택배 집하 완료")?.id)
        assertEquals(CarrierCatalog.ID_ROSEN, CarrierCatalog.detectByKeyword("로젠택배에서 보내드립니다")?.id)
        assertEquals(CarrierCatalog.ID_EPOST, CarrierCatalog.detectByKeyword("우체국택배 등기번호 안내")?.id)
        assertEquals(CarrierCatalog.ID_CU, CarrierCatalog.detectByKeyword("CU편의점택배 배송 알림")?.id)
        assertEquals(CarrierCatalog.ID_GS25, CarrierCatalog.detectByKeyword("GS25편의점택배 반값택배")?.id)
        assertEquals(CarrierCatalog.ID_KD, CarrierCatalog.detectByKeyword("경동택배 화물 안내")?.id)
        assertEquals(CarrierCatalog.ID_DAESIN, CarrierCatalog.detectByKeyword("대신택배 운송장 안내")?.id)
    }

    @Test
    fun detectByKeywordFindsGlobalAndCustomsCarriers() {
        assertEquals(CarrierCatalog.ID_DHL, CarrierCatalog.detectByKeyword("DHL Express 배송 정보")?.id)
        assertEquals(CarrierCatalog.ID_FEDEX, CarrierCatalog.detectByKeyword("FedEx tracking update")?.id)
        assertEquals(CarrierCatalog.ID_UPS, CarrierCatalog.detectByKeyword("UPS 배송 완료 안내")?.id)
        assertEquals(CarrierCatalog.ID_UNIPASS, CarrierCatalog.detectByKeyword("[관세청 유니패스] 화물관리번호 안내")?.id)
        assertEquals(CarrierCatalog.ID_EPOST, CarrierCatalog.detectByKeyword("EMS 국제우편 도착 안내")?.id)
    }

    @Test
    fun realCarrierKeywordWinsOverMarketplaceKeyword() {
        val text = "[쿠팡] 주문하신 상품이 배송 출발했습니다. 운송장번호: 1234567890 (CJ대한통운)"
        assertEquals(CarrierCatalog.ID_CJ, CarrierCatalog.detectByKeyword(text)?.id)
        assertEquals(CarrierCatalog.ID_EPOST, CarrierCatalog.detectByKeyword("[알리익스프레스] 운송장번호 6123456789012 (우체국택배)")?.id)
    }

    @Test
    fun marketplaceKeywordAloneFallsBackToOther() {
        val carrier = CarrierCatalog.detectByKeyword("[쿠팡] 상품 준비가 시작되었어요. 운송장번호 9876543210")
        assertNotNull(carrier)
        assertEquals(CarrierCatalog.ID_OTHER, carrier?.id)
        assertEquals(CarrierCatalog.ID_OTHER, CarrierCatalog.detectByKeyword("[테무] 주문 상품 안내")?.id)
    }

    @Test
    fun shortAsciiKeywordsNeedWordBoundaries() {
        assertNull(CarrierCatalog.detectByKeyword("GROUPS 할인 안내"))
        assertEquals(CarrierCatalog.ID_UPS, CarrierCatalog.detectByKeyword("UPS 배송 알림")?.id)
        assertEquals(CarrierCatalog.ID_DHL, CarrierCatalog.detectByKeyword("DHL코리아 발송 안내")?.id)
        assertNull(CarrierCatalog.detectByKeyword("오늘 점심 메뉴는 김치찌개"))
    }

    @Test
    fun inferFromTrackingDetectsDistinctiveFormats() {
        assertEquals(CarrierCatalog.ID_UPS, CarrierCatalog.inferFromTracking("1Z999AA10123456784")?.id)
        assertEquals(CarrierCatalog.ID_UPS, CarrierCatalog.inferFromTracking("1z 999aa1-0123456784")?.id)
        assertEquals(CarrierCatalog.ID_EPOST, CarrierCatalog.inferFromTracking("EE123456789KR")?.id)
        assertEquals(CarrierCatalog.ID_LOTTE, CarrierCatalog.inferFromTracking("2144-0567-8901")?.id)
        assertEquals(CarrierCatalog.ID_LOTTE, CarrierCatalog.inferFromTracking("214505678901")?.id)
        assertEquals(CarrierCatalog.ID_EPOST, CarrierCatalog.inferFromTracking("6123456789012")?.id)
    }

    @Test
    fun inferFromTrackingReturnsNullForAmbiguousDomesticNumbers() {
        assertNull(CarrierCatalog.inferFromTracking("123456789012"))
        assertNull(CarrierCatalog.inferFromTracking("1234567890"))
        assertNull(CarrierCatalog.inferFromTracking(""))
        assertNull(CarrierCatalog.inferFromTracking("abc"))
    }

    @Test
    fun normalizeStripsHyphensSpacesAndKoreanText() {
        assertEquals("123456789012", CarrierCatalog.normalizeTrackingNumber("1234-5678-9012"))
        assertEquals("123456789012", CarrierCatalog.normalizeTrackingNumber("1234 - 5678 - 9012"))
        assertEquals("123456789012", CarrierCatalog.normalizeTrackingNumber("운송장 1234-5678-9012"))
        assertEquals("1Z999AA10123456784", CarrierCatalog.normalizeTrackingNumber("1z 999aa1-0123456784"))
    }

    @Test
    fun trackingUrlReplacesAndEncodesPlaceholder() {
        val cjUrl = CarrierCatalog.trackingUrl(CarrierCatalog.cj, "1234-5678-9012")
        assertEquals("https://trace.cjlogistics.com/web/detail.jsp?slipno=123456789012", cjUrl)

        CarrierCatalog.all.forEach { carrier ->
            val url = CarrierCatalog.trackingUrl(carrier, "1234567890")
            assertTrue("${carrier.name} URL 이 https 가 아님: $url", url.startsWith("https://"))
            assertFalse("${carrier.name} URL 에 {tracking} 미치환: $url", url.contains("{tracking}"))
            if (carrier.id != CarrierCatalog.ID_UNIPASS) {
                assertTrue("${carrier.name} URL 에 운송장번호 누락: $url", url.contains("1234567890"))
            }
        }
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.hanjin, "1234567890").contains("hanjin.com"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.lotte, "214405678901").contains("lotteglogis.com"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.rosen, "30123456789").contains("ilogen.com"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.epost, "6123456789012").contains("epost.go.kr"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.cu, "123456789012").contains("cupost.co.kr"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.gs25, "1234567890").contains("cvsnet.co.kr"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.fedex, "123456789012").contains("fedex.com"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.dhl, "1234567890").contains("dhl.com"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.ups, "1Z999AA10123456784").contains("ups.com"))
    }

    @Test
    fun unipassAndNaverSearchUrls() {
        assertTrue(CarrierCatalog.unipassUrl().startsWith("https://unipass.customs.go.kr/"))
        assertTrue(CarrierCatalog.trackingUrl(CarrierCatalog.unipass, "202612345678901") == CarrierCatalog.unipassUrl())
        val naver = CarrierCatalog.naverSearchUrl(CarrierCatalog.cj, "1234-5678-9012")
        assertTrue(naver.startsWith("https://search.naver.com/search.naver?query="))
        assertTrue(naver.contains("123456789012"))
        assertFalse(naver.contains(" "))
    }

    @Test
    fun validateTrackingNumberAcceptsDomesticAndGlobalFormats() {
        assertNull(CarrierCatalog.validateTrackingNumber("1234-5678-9012", CarrierCatalog.cj))
        assertNull(CarrierCatalog.validateTrackingNumber("1234567890", CarrierCatalog.hanjin))
        assertNull(CarrierCatalog.validateTrackingNumber("6123456789012", CarrierCatalog.epost))
        assertNull(CarrierCatalog.validateTrackingNumber("1Z999AA10123456784", CarrierCatalog.ups))
        assertNull(CarrierCatalog.validateTrackingNumber("EE123456789KR", CarrierCatalog.epost))
        assertNotNull(CarrierCatalog.validateTrackingNumber("12345", CarrierCatalog.cj))
        assertNotNull(CarrierCatalog.validateTrackingNumber("123456789012345", CarrierCatalog.cj))
        assertNotNull(CarrierCatalog.validateTrackingNumber("", CarrierCatalog.cj))
        assertNull(CarrierCatalog.validateTrackingNumber("202612345678901", CarrierCatalog.unipass))
        assertNotNull(CarrierCatalog.validateTrackingNumber("12345", CarrierCatalog.unipass))
    }

    @Test
    fun sweetTrackerCodesMatchOfficialTable() {
        assertEquals("04", CarrierCatalog.cj.sweetTrackerCode)
        assertEquals("05", CarrierCatalog.hanjin.sweetTrackerCode)
        assertEquals("08", CarrierCatalog.lotte.sweetTrackerCode)
        assertEquals("06", CarrierCatalog.rosen.sweetTrackerCode)
        assertEquals("01", CarrierCatalog.epost.sweetTrackerCode)
        assertEquals("46", CarrierCatalog.cu.sweetTrackerCode)
        assertEquals("24", CarrierCatalog.gs25.sweetTrackerCode)
        assertEquals("23", CarrierCatalog.kd.sweetTrackerCode)
        assertEquals("22", CarrierCatalog.daesin.sweetTrackerCode)
        assertEquals("13", CarrierCatalog.dhl.sweetTrackerCode)
        assertEquals("21", CarrierCatalog.fedex.sweetTrackerCode)
        assertEquals("14", CarrierCatalog.ups.sweetTrackerCode)
        assertNull(CarrierCatalog.unipass.sweetTrackerCode)
    }

    @Test
    fun needsUnipassOnlyForCustomsGlobalOrCargoNumber() {
        assertTrue(CarrierCatalog.needsUnipass(CarrierCatalog.ID_UNIPASS, ""))
        assertTrue(CarrierCatalog.needsUnipass(CarrierCatalog.ID_CJ, "202612345678901"))
        assertTrue(CarrierCatalog.needsUnipass(CarrierCatalog.ID_DHL, ""))
        assertFalse(CarrierCatalog.needsUnipass(CarrierCatalog.ID_CJ, ""))
        assertFalse(CarrierCatalog.needsUnipass(CarrierCatalog.ID_OTHER, ""))
    }

    @Test
    fun byIdFallsBackToOther() {
        assertEquals(CarrierCatalog.ID_CJ, CarrierCatalog.byId("cj").id)
        assertEquals(CarrierCatalog.ID_OTHER, CarrierCatalog.byId("없는택배사").id)
        assertEquals(CarrierCatalog.ID_OTHER, CarrierCatalog.byId(null).id)
    }
}
