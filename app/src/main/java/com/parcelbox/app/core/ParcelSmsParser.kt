package com.parcelbox.app.core

import com.parcelbox.app.data.ParsedParcel
import com.parcelbox.app.data.ParcelStatus

/**
 * 한국 택배 문자(SMS · 알림톡) 파서.
 *
 * - 택배사: 카탈로그 키워드 → 운송장번호 형식 추정 → 대체(쿠팡·알리·테무 …) 순서로 판별
 * - 운송장번호: "운송장번호/송장번호/등기번호/물품번호/화물관리번호" 라벨 우선, 없으면 10~20자리 숫자·
 *   하이픈 묶음·1Z/EMS 형식. 휴대폰·대표번호는 제외하고 하이픈·공백을 제거한다.
 * - 상태: 배송완료 > 배달출발 > 통관 > 집하 > 등록 > 이동중 순으로 판별 (없으면 등록됨)
 * - 오탐 차단: 인증번호(OTP)·광고(수신거부/광고 표기)·카드·은행 문자는 등록하지 않는다.
 *
 * Android 의존이 없는 순수 Kotlin 이라 JVM 단위 테스트로 검증한다.
 */
object ParcelSmsParser {

    private const val SPACED_NUMBER = """\d{2,4}(?:(?:\s*-\s*|\s+)\d{3,4}){1,3}"""

    private val OTP_MARKERS = listOf(
        "인증번호", "인증 코드", "인증코드", "OTP", "비밀번호", "verification code",
        "보안코드", "1회용 비밀번호", "일회용 비밀번호",
    )

    private val HARD_AD_MARKERS = listOf(
        "무료수신거부", "수신거부", "(광고)", "[광고]", "광고문자", "광고성", "광고입니다",
    )

    private val SOFT_AD_MARKERS = listOf(
        "이벤트", "쿠폰", "할인", "프로모션", "특가", "세일", "당첨", "경품",
        "대출", "리딩방", "투자", "상품권", "포인트 적립", "청약", "보험료",
    )

    private val BANK_CARD_MARKERS = listOf(
        "잔액", "출금", "입금되었", "이체 완료", "이체되었", "승인금액", "결제되었",
        "결제금액", "사용하셨습니다", "사용금액", "카드승인", "체크카드", "신용카드",
        "대금이 청구", "청구예정", "정기결제", "자동이체", "송금", "일시불",
    )

    private val PARCEL_CONTEXT_MARKERS = listOf(
        "택배", "운송장", "송장", "등기번호", "배송", "집하", "배달", "통관",
        "화물관리번호", "물품번호", "반값택배", "postbox", "cupost", "포스트박스",
        "유니패스", "관세청", "주문하신", "주문 상품",
    )

    private val DELIVERED_KEYWORDS = listOf(
        "배송완료", "배송 완료", "배달완료", "배달 완료", "인수 완료", "수령 완료",
        "배송이 완료", "배달이 완료", "배송되었습니다", "배달되었습니다", "인수되었습니다",
        "수령하셨습니다", "배달 완료되었습니다", "배송 완료되었습니다", "delivered",
    )

    private val OUT_FOR_DELIVERY_KEYWORDS = listOf(
        "배달출발", "배송출발", "배달 출발", "배송 출발", "배달준비", "out for delivery",
    )

    private val CUSTOMS_KEYWORDS = listOf(
        "통관", "수입신고", "관세청", "유니패스", "UNI-PASS", "화물관리번호",
    )

    private val PICKED_UP_KEYWORDS = listOf(
        "집하", "접수", "입고", "발송준비", "상품 인수", "배송준비", "물류센터", "picked up",
    )

    private val REGISTERED_KEYWORDS = listOf(
        "등록", "발급", "송장 생성", "예약 접수",
    )

    private val IN_TRANSIT_KEYWORDS = listOf(
        "이동중", "이동 중", "배송중", "배송 중", "배달중", "배달 중", "상품 이동",
        "배송 시작", "배송이 시작", "발송 시작", "발송이 시작", "in transit", "on the way",
        "터미널", "분류", "출고", "발송",
    )

    private val labeledNumberPatterns: List<Regex> = listOf(
        Regex(
            """(?:운송장|송장)\s*(?:번호)?\s*(?:No\.?)?\s*(?:는|은|이|가)?\s*[:：]?\s*([0-9A-Za-z][0-9A-Za-z\-]{7,23}|$SPACED_NUMBER)""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """(?:등기번호|물품번호|운송물번호)\s*(?:는|은|이|가)?\s*[:：]?\s*([0-9A-Za-z][0-9A-Za-z\-]{7,23}|$SPACED_NUMBER)""",
        ),
        Regex(
            """(?:화물관리번호|Master\s*B/L|House\s*B/L|B/L\s*번호?)\s*(?:는|은|이|가)?\s*[:：]?\s*([0-9A-Za-z][0-9A-Za-z\-]{7,23})""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """(?:invoice|tracking)\s*(?:no\.?|number|#|id)?\s*[:：.#]?\s*([0-9A-Za-z][0-9A-Za-z\-]{7,23})""",
            RegexOption.IGNORE_CASE,
        ),
    )

    private val alnumTrackingPattern =
        Regex("""(?<![0-9A-Za-z])(1Z[0-9A-Z]{16}|[A-Z]{2}\d{9}[A-Z]{2})(?![0-9A-Za-z])""")

    private val hyphenGroupPattern =
        Regex("""(?<![0-9])(\d{2,4}(?:\s*-\s*\d{3,4}){1,3})(?![0-9])""")

    private val longDigitPattern = Regex("""(?<![0-9])(\d{10,20})(?![0-9])""")

    private val itemPatterns: List<Regex> = listOf(
        Regex("""(?:상품명|품목명|품목|상품)\s*[:：]\s*([^\n\r]{1,60})"""),
        Regex("""(?:상품명|품목명|품목)\s+([^\n\r]{1,60})"""),
    )

    private val trailingStatusWords = listOf(
        "배송 완료되었습니다", "배송완료 되었습니다", "배송완료되었습니다",
        "배송 완료", "배송완료", "배달완료", "배달 완료", "배달출발", "배송출발",
        "배송중", "배송 중", "이동중", "집하", "도착", "예정",
    )

    private val phoneMobile = Regex("^01[016789]\\d{7,8}$")
    private val phoneSeoul = Regex("^02\\d{7,8}$")
    private val phoneArea = Regex("^0[3-6][1-9]\\d{7,8}$")
    private val phoneRepresentative = Regex("^(15|16|18|19)\\d{6}$")

    /**
     * 문자 본문을 해석한다. 택배 문자가 아니거나 운송장번호를 찾지 못하면 null.
     * [carrierHint] 를 주면 키워드 판별 대신 그 택배사로 간주한다.
     */
    fun parse(rawText: String, carrierHint: Carrier? = null): ParsedParcel? {
        val text = rawText.trim()
        if (text.length < 10) return null

        // 1) 인증번호·광고(수신거부/광고 표기)는 무조건 제외
        if (containsAny(text, OTP_MARKERS)) return null
        if (containsAny(text, HARD_AD_MARKERS)) return null

        val keywordCarrier = carrierHint ?: CarrierCatalog.detectByKeyword(text)
        val labeledCandidates = extractLabeledCandidates(text)
        val candidates = if (labeledCandidates.isNotEmpty()) labeledCandidates else extractGenericCandidates(text)
        if (candidates.isEmpty()) return null

        var number: String? = null
        var carrier: Carrier? = null
        for (candidate in candidates) {
            if (isPhoneLike(candidate)) continue
            val inferredCarrier = keywordCarrier
                ?: CarrierCatalog.inferFromTracking(candidate)
                ?: CarrierCatalog.other
            if (CarrierCatalog.validateTrackingNumber(candidate, inferredCarrier) == null) {
                number = candidate
                carrier = inferredCarrier
                break
            }
            // 운송장 형식이 아닌 15~20자리 숫자는 해외직구 화물관리번호(유니패스)로 본다.
            if (keywordCarrier == null && candidate.length in 15..20 && candidate.all { it.isDigit() }) {
                if (CarrierCatalog.validateTrackingNumber(candidate, CarrierCatalog.unipass) == null) {
                    number = candidate
                    carrier = CarrierCatalog.unipass
                    break
                }
            }
        }
        val chosenNumber = number ?: return null
        val chosenCarrier = carrier ?: return null

        val hasExplicitLabel = labeledCandidates.isNotEmpty()
        val hasParcelContext = containsAny(text, PARCEL_CONTEXT_MARKERS)
        val parcelSignal = keywordCarrier != null || hasParcelContext || hasExplicitLabel ||
            CarrierCatalog.detectByKeyword(text) != null
        if (!parcelSignal) return null

        val detectedStatus = detectStatus(text)
        val strongStatus = detectedStatus == ParcelStatus.DELIVERED ||
            detectedStatus == ParcelStatus.OUT_FOR_DELIVERY ||
            detectedStatus == ParcelStatus.CUSTOMS ||
            detectedStatus == ParcelStatus.PICKED_UP

        // 2) 카드·은행 문자 차단: 택배 라벨도 택배사 이름도 없으면 카드/은행 문자로 본다.
        if (containsAny(text, BANK_CARD_MARKERS) && !hasExplicitLabel && keywordCarrier == null) return null

        // 3) 광고성 문구 차단: 운송장 라벨·택배사 이름·뚜렷한 진행 상태가 없으면 광고로 본다.
        if (containsAny(text, SOFT_AD_MARKERS) && !hasExplicitLabel && keywordCarrier == null && !strongStatus) {
            return null
        }

        val status = detectedStatus ?: ParcelStatus.REGISTERED
        val itemName = extractItemName(text)
        val customsNumber = when {
            chosenCarrier.id == CarrierCatalog.ID_UNIPASS -> chosenNumber
            containsAny(text, listOf("화물관리번호")) -> chosenNumber
            else -> ""
        }

        return ParsedParcel(
            carrierId = chosenCarrier.id,
            trackingNumber = chosenNumber,
            itemName = itemName,
            status = status,
            customsNumber = customsNumber,
            eventText = status.label,
            rawText = text.take(300),
        )
    }

    /** 문자가 택배 관련인지(운송장번호 유무와 무관) 대략 판별한다. */
    fun looksLikeParcelSms(text: String): Boolean =
        CarrierCatalog.detectByKeyword(text) != null || containsAny(text, PARCEL_CONTEXT_MARKERS)

    /** 상태 키워드 판별. 없으면 null. */
    fun detectStatus(text: String): ParcelStatus? = when {
        containsAny(text, DELIVERED_KEYWORDS) -> ParcelStatus.DELIVERED
        containsAny(text, OUT_FOR_DELIVERY_KEYWORDS) -> ParcelStatus.OUT_FOR_DELIVERY
        containsAny(text, CUSTOMS_KEYWORDS) -> ParcelStatus.CUSTOMS
        containsAny(text, PICKED_UP_KEYWORDS) -> ParcelStatus.PICKED_UP
        containsAny(text, REGISTERED_KEYWORDS) -> ParcelStatus.REGISTERED
        containsAny(text, IN_TRANSIT_KEYWORDS) -> ParcelStatus.IN_TRANSIT
        else -> null
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it, ignoreCase = true) }

    private fun extractLabeledCandidates(text: String): List<String> {
        val results = linkedSetOf<String>()
        for (pattern in labeledNumberPatterns) {
            for (match in pattern.findAll(text)) {
                val cleaned = CarrierCatalog.normalizeTrackingNumber(match.groupValues[1])
                if (cleaned.length in 8..24) results += cleaned
            }
        }
        return results.toList()
    }

    private fun extractGenericCandidates(text: String): List<String> {
        val results = linkedSetOf<String>()
        for (match in alnumTrackingPattern.findAll(text)) {
            results += CarrierCatalog.normalizeTrackingNumber(match.groupValues[1])
        }
        for (match in hyphenGroupPattern.findAll(text)) {
            val cleaned = CarrierCatalog.normalizeTrackingNumber(match.groupValues[1])
            if (cleaned.length in 10..14) results += cleaned
        }
        for (match in longDigitPattern.findAll(text)) {
            results += match.groupValues[1]
        }
        return results.toList()
    }

    private fun isPhoneLike(digits: String): Boolean =
        phoneMobile.matches(digits) ||
            phoneSeoul.matches(digits) ||
            phoneArea.matches(digits) ||
            phoneRepresentative.matches(digits)

    private fun extractItemName(text: String): String {
        for (pattern in itemPatterns) {
            val match = pattern.find(text) ?: continue
            val cleaned = cleanItemName(match.groupValues[1])
            if (cleaned.isNotBlank()) return cleaned
        }
        return ""
    }

    private fun cleanItemName(raw: String): String {
        var s = raw.trim()
        val cutMarkers = listOf(
            " 운송장", " 송장", " 문의", " 배송조회", " 조회", " (", "(", "[", "/", "|",
            " 등기", " 화물", " 배송", " 배달",
        )
        for (marker in cutMarkers) {
            val index = s.indexOf(marker)
            if (index > 0) s = s.substring(0, index)
        }
        s = s.trim().trim('"', '\'', ',', '.', ']', ')', ':')
        for (word in trailingStatusWords) {
            if (s.endsWith(word)) s = s.removeSuffix(word).trim()
        }
        s = s.trim().trim('"', '\'', ',', '.', ']', ')', ':')
        return s.take(40).trim()
    }
}
