package com.parcelbox.app.core

import com.parcelbox.app.data.ParcelStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParcelSmsParserTest {

    // ---------- 택배사별 실제 한국 문자 예시 ----------

    @Test
    fun cjDeliveredWithHyphenAndItemName() {
        val text = """
            [CJ대한통운] 고객님의 상품이 배송완료 되었습니다.
            운송장번호: 1234-5678-9012
            상품명: 무선이어폰
        """.trimIndent()
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_CJ, parsed!!.carrierId)
        assertEquals("123456789012", parsed.trackingNumber)
        assertEquals(ParcelStatus.DELIVERED, parsed.status)
        assertEquals("무선이어폰", parsed.itemName)
        assertEquals("", parsed.customsNumber)
    }

    @Test
    fun cjPickupStatus() {
        val text = "[CJ대한통운] 고객님의 소중한 상품이 집하 되었습니다. 운송장번호:6812-3456-7890 상품명: 생수 2박스"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_CJ, parsed!!.carrierId)
        assertEquals("681234567890", parsed.trackingNumber)
        assertEquals(ParcelStatus.PICKED_UP, parsed.status)
        assertEquals("생수 2박스", parsed.itemName)
    }

    @Test
    fun cjOutForDelivery() {
        val text = "[CJ대한통운] 고객님의 상품이 배송출발 되었습니다. 운송장번호 123456789012 상품명: 생수 2박스"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_CJ, parsed!!.carrierId)
        assertEquals("123456789012", parsed.trackingNumber)
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, parsed.status)
        assertEquals("생수 2박스", parsed.itemName)
    }

    @Test
    fun hanjinOutForDeliveryWithParenthesizedItem() {
        val text = "[한진택배] 고객님의 상품이 배달출발 되었습니다. 운송장번호: 1234567890 (상품명: 전자제품)"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_HANJIN, parsed!!.carrierId)
        assertEquals("1234567890", parsed.trackingNumber)
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, parsed.status)
        assertEquals("전자제품", parsed.itemName)
    }

    @Test
    fun lottePickupWithTwelveDigits() {
        val text = "[롯데택배] 고객님의 상품이 집하되었습니다. 운송장번호: 214405678901 상품명: 세탁세제"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_LOTTE, parsed!!.carrierId)
        assertEquals("214405678901", parsed.trackingNumber)
        assertEquals(ParcelStatus.PICKED_UP, parsed.status)
        assertEquals("세탁세제", parsed.itemName)
    }

    @Test
    fun rosenInTransitWithElevenDigits() {
        val text = "[로젠택배] 고객님의 상품이 배송중입니다. 송장번호 30123456789 상품명: 책상"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_ROSEN, parsed!!.carrierId)
        assertEquals("30123456789", parsed.trackingNumber)
        assertEquals(ParcelStatus.IN_TRANSIT, parsed.status)
        assertEquals("책상", parsed.itemName)
    }

    @Test
    fun epostRegisteredMailNumber() {
        val text = "[우체국택배] 등기번호 6123456789012 상품이 접수되었습니다."
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_EPOST, parsed!!.carrierId)
        assertEquals("6123456789012", parsed.trackingNumber)
        assertEquals(ParcelStatus.PICKED_UP, parsed.status)
    }

    @Test
    fun cuConveniencePickup() {
        val text = "[CU편의점택배] 물품번호 123456789012 이 집하되었습니다. CU POST"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_CU, parsed!!.carrierId)
        assertEquals("123456789012", parsed.trackingNumber)
        assertEquals(ParcelStatus.PICKED_UP, parsed.status)
    }

    @Test
    fun gs25HalfPriceOutForDelivery() {
        val text = "[GS25편의점택배] 반값택배 1234567890 배송출발 하였습니다."
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_GS25, parsed!!.carrierId)
        assertEquals("1234567890", parsed.trackingNumber)
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, parsed.status)
    }

    @Test
    fun kdFreightInTransit() {
        val text = "[경동택배] 화물 12345678901 배송중입니다."
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_KD, parsed!!.carrierId)
        assertEquals("12345678901", parsed.trackingNumber)
        assertEquals(ParcelStatus.IN_TRANSIT, parsed.status)
    }

    @Test
    fun daesinFreightPickup() {
        val text = "[대신택배] 운송장번호 1234567890123 화물이 집하되었습니다."
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_DAESIN, parsed!!.carrierId)
        assertEquals("1234567890123", parsed.trackingNumber)
        assertEquals(ParcelStatus.PICKED_UP, parsed.status)
    }

    @Test
    fun coupangSmsUsesCarrierNamedInParentheses() {
        val text = "[쿠팡] 주문하신 상품이 배송 출발했습니다. 운송장번호: 1234567890 (CJ대한통운)"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_CJ, parsed!!.carrierId)
        assertEquals("1234567890", parsed.trackingNumber)
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, parsed.status)
    }

    @Test
    fun coupangSmsWithoutCarrierFallsBackToOther() {
        val text = "[쿠팡] 상품 준비가 시작되었어요. 운송장번호 9876543210"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_OTHER, parsed!!.carrierId)
        assertEquals("9876543210", parsed.trackingNumber)
        assertEquals(ParcelStatus.REGISTERED, parsed.status)
    }

    @Test
    fun aliexpressSmsWithDomesticCarrier() {
        val text = "[알리익스프레스] 국내 배송이 시작되었습니다. 운송장번호: 6123456789012 (우체국택배)"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_EPOST, parsed!!.carrierId)
        assertEquals("6123456789012", parsed.trackingNumber)
        assertEquals(ParcelStatus.IN_TRANSIT, parsed.status)
    }

    @Test
    fun temuSmsDeliveredWithOtherCarrier() {
        val text = "[테무] 주문하신 상품이 배송완료 되었습니다. 운송장번호 445566778899"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_OTHER, parsed!!.carrierId)
        assertEquals("445566778899", parsed.trackingNumber)
        assertEquals(ParcelStatus.DELIVERED, parsed.status)
    }

    @Test
    fun unipassCustomsSmsUsesCargoNumberAsCustomsNumber() {
        val text = "[관세청 유니패스] 화물관리번호 202612345678901 통관 진행 중입니다. 수입신고 접수됨."
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_UNIPASS, parsed!!.carrierId)
        assertEquals("202612345678901", parsed.trackingNumber)
        assertEquals("202612345678901", parsed.customsNumber)
        assertEquals(ParcelStatus.CUSTOMS, parsed.status)
    }

    // ---------- 표기 변형 (하이픈/공백/라벨) ----------

    @Test
    fun spacedHyphenNumberIsNormalized() {
        val text = "[CJ대한통운] 운송장 번호 : 1234 - 5678 - 9012 배송중"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_CJ, parsed!!.carrierId)
        assertEquals("123456789012", parsed.trackingNumber)
        assertEquals(ParcelStatus.IN_TRANSIT, parsed.status)
    }

    @Test
    fun registeredStatusForTrackingIssuedMessage() {
        val text = "[CJ대한통운] 운송장번호가 등록되었습니다. 운송장번호: 123456789012"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals("123456789012", parsed!!.trackingNumber)
        assertEquals(ParcelStatus.REGISTERED, parsed.status)
    }

    @Test
    fun itemNameWithoutColonIsExtracted() {
        val text = "[한진택배] 상품명 무선마우스 배송중입니다. 운송장번호 123456789012"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals("무선마우스", parsed!!.itemName)
        assertEquals(ParcelStatus.IN_TRANSIT, parsed.status)
    }

    @Test
    fun phoneNumberIsNotTakenAsTrackingNumber() {
        val text = "[한진택배] 배송기사 010-1234-5678 연락 요망. 운송장번호 123456789012"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals("123456789012", parsed!!.trackingNumber)
    }

    @Test
    fun messageWithOnlyPhoneNumberIsRejected() {
        val text = "[한진택배] 배송기사 010-2222-3333 번호로 연락주세요"
        assertNull(ParcelSmsParser.parse(text))
    }

    @Test
    fun representativeNumberIsNotTrackingNumber() {
        val text = "[CJ대한통운] 문의 1588-1255"
        assertNull(ParcelSmsParser.parse(text))
    }

    @Test
    fun globalUpsNumberIsAccepted() {
        val text = "[UPS] Your package is out for delivery. Tracking No: 1Z999AA10123456784"
        val parsed = ParcelSmsParser.parse(text)
        assertNotNull(parsed)
        assertEquals(CarrierCatalog.ID_UPS, parsed!!.carrierId)
        assertEquals("1Z999AA10123456784", parsed.trackingNumber)
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, parsed.status)
    }

    // ---------- 오탐 차단 (OTP · 광고 · 카드/은행) ----------

    @Test
    fun otpMessageIsRejected() {
        assertNull(ParcelSmsParser.parse("[CJ대한통운] 인증번호 123456 을 입력해 주세요. 운송장번호 123456789012"))
        assertNull(ParcelSmsParser.parse("[카카오] 인증번호 123456 (2분 내 입력)"))
        assertNull(ParcelSmsParser.parse("OTP verification code 123456 for your order"))
    }

    @Test
    fun hardAdMessageIsRejected() {
        assertNull(
            ParcelSmsParser.parse("[광고] 택배 대량발송 이벤트! 운송장번호 123456789012 신청하세요. 무료수신거부 080-000-0000")
        )
        assertNull(
            ParcelSmsParser.parse("[OK캐쉬백] 이벤트 참여하고 123456789012 포인트 적립하세요. 무료수신거부")
        )
    }

    @Test
    fun softAdMessageWithoutParcelSignalsIsRejected() {
        val text = "택배 대량발송 이벤트! 쿠폰 지급 123456789012 문의"
        assertNull(ParcelSmsParser.parse(text))
    }

    @Test
    fun cardPaymentMessageIsRejectedEvenWithDeliveryWord() {
        val text = "[신한카드] 온라인결제 배송비 3,000원 사용하셨습니다. 승인번호 1234567890"
        assertNull(ParcelSmsParser.parse(text))
    }

    @Test
    fun bankTransferMessageIsRejected() {
        val text = "[OO은행] 123456789012 입금되었습니다. 잔액 1,234,567원"
        assertNull(ParcelSmsParser.parse(text))
    }

    @Test
    fun unrelatedTextAndShortTextAreRejected() {
        assertNull(ParcelSmsParser.parse(""))
        assertNull(ParcelSmsParser.parse("안녕"))
        assertNull(ParcelSmsParser.parse("내일 회의는 10시에 시작합니다. 장소는 3층 회의실"))
        assertNull(ParcelSmsParser.parse("택배 언제 와?"))
    }

    @Test
    fun looksLikeParcelSmsRecognisesParcelContextOnly() {
        assertTrue(ParcelSmsParser.looksLikeParcelSms("[CJ대한통운] 고객님의 상품이 배송완료 되었습니다."))
        assertTrue(ParcelSmsParser.looksLikeParcelSms("운송장번호가 등록되었습니다"))
        assertFalse(ParcelSmsParser.looksLikeParcelSms("오늘 점심 메뉴는 김치찌개"))
        assertFalse(ParcelSmsParser.looksLikeParcelSms("인증번호 123456"))
    }

    @Test
    fun statusDetectionKeywords() {
        assertEquals(ParcelStatus.DELIVERED, ParcelSmsParser.detectStatus("고객님께 배달되었습니다"))
        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, ParcelSmsParser.detectStatus("배달 준비가 완료되어 배송 출발합니다"))
        assertEquals(ParcelStatus.CUSTOMS, ParcelSmsParser.detectStatus("수입신고가 접수되었습니다"))
        assertEquals(ParcelStatus.PICKED_UP, ParcelSmsParser.detectStatus("터미널에 입고되었습니다"))
        assertEquals(ParcelStatus.REGISTERED, ParcelSmsParser.detectStatus("운송장이 발급되었습니다"))
        assertEquals(ParcelStatus.IN_TRANSIT, ParcelSmsParser.detectStatus("상품이 이동 중입니다"))
        assertNull(ParcelSmsParser.detectStatus("안내 문구"))
    }
}
