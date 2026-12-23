package com.parcelbox.app.core

import java.net.URLEncoder

/** 택배사 분류. */
enum class CarrierKind(val label: String) {
    DOMESTIC("국내 택배"),
    CONVENIENCE("편의점 택배"),
    FREIGHT("화물 택배"),
    GLOBAL("해외 특송"),
    CUSTOMS("통관 조회"),
    OTHER("기타"),
}

/**
 * 지원 택배사 한 곳.
 *
 * [trackingUrlTemplate] 의 `{tracking}` 자리에 URL 인코딩된 운송장번호를 채워 공식 조회 페이지를 연다.
 * [sweetTrackerCode] 는 스마트택배(SweetTracker) API 의 t_code (없으면 실시간 JSON 조회 미지원).
 */
data class Carrier(
    val id: String,
    val name: String,
    val shortName: String,
    val kind: CarrierKind,
    val sweetTrackerCode: String?,
    val trackingUrlTemplate: String,
    val smsKeywords: List<String>,
    val note: String = "",
)

/**
 * 택배사 카탈로그 · 운송장번호 추정 · 공식 조회 URL 생성.
 * Android 의존이 없는 순수 Kotlin 이라 JVM 단위 테스트로 검증한다.
 */
object CarrierCatalog {

    const val ID_CJ = "cj"
    const val ID_HANJIN = "hanjin"
    const val ID_LOTTE = "lotte"
    const val ID_ROSEN = "rosen"
    const val ID_EPOST = "epost"
    const val ID_CU = "cu"
    const val ID_GS25 = "gs25"
    const val ID_KD = "kd"
    const val ID_DAESIN = "daesin"
    const val ID_DHL = "dhl"
    const val ID_FEDEX = "fedex"
    const val ID_UPS = "ups"
    const val ID_UNIPASS = "unipass"
    const val ID_OTHER = "other"

    val UNIPASS_URL = "https://unipass.customs.go.kr/csp/index.do?tgMenuId=MYC_MNU_00000450"

    val cj = Carrier(
        id = ID_CJ,
        name = "CJ대한통운",
        shortName = "CJ",
        kind = CarrierKind.DOMESTIC,
        sweetTrackerCode = "04",
        trackingUrlTemplate = "https://trace.cjlogistics.com/web/detail.jsp?slipno={tracking}",
        smsKeywords = listOf("CJ대한통운", "대한통운", "CJ택배", "CJ로지스틱스", "CJ Logistics"),
        note = "운송장번호에서 하이픈을 뺀 숫자로 조회돼요.",
    )

    val hanjin = Carrier(
        id = ID_HANJIN,
        name = "한진택배",
        shortName = "한진",
        kind = CarrierKind.DOMESTIC,
        sweetTrackerCode = "05",
        trackingUrlTemplate = "https://www.hanjin.com/kor/CMS/DeliveryMgr/WaybillResult.do?mCode=MN038&schLang=KR&wblnumText2={tracking}",
        smsKeywords = listOf("한진택배", "한진화물", "한진"),
    )

    val lotte = Carrier(
        id = ID_LOTTE,
        name = "롯데택배",
        shortName = "롯데",
        kind = CarrierKind.DOMESTIC,
        sweetTrackerCode = "08",
        trackingUrlTemplate = "https://www.lotteglogis.com/open/tracking?InvNo={tracking}",
        smsKeywords = listOf("롯데택배", "롯데글로벌로지스", "롯데택배(주)"),
        note = "운송장번호 숫자만 입력하면 조회돼요.",
    )

    val rosen = Carrier(
        id = ID_ROSEN,
        name = "로젠택배",
        shortName = "로젠",
        kind = CarrierKind.DOMESTIC,
        sweetTrackerCode = "06",
        trackingUrlTemplate = "https://www.ilogen.com/web/personal/trace/{tracking}",
        smsKeywords = listOf("로젠택배", "로젠"),
    )

    val epost = Carrier(
        id = ID_EPOST,
        name = "우체국택배",
        shortName = "우체국",
        kind = CarrierKind.DOMESTIC,
        sweetTrackerCode = "01",
        trackingUrlTemplate = "https://service.epost.go.kr/trace.RetrieveDomRigiTraceList.comm?displayHeader=N&sid1={tracking}",
        smsKeywords = listOf("우체국택배", "우체국 소포", "우체국소포", "우체국EMS", "우체국", "EMS"),
        note = "등기번호 13자리 또는 EMS 번호로 조회돼요.",
    )

    val cu = Carrier(
        id = ID_CU,
        name = "CU편의점택배",
        shortName = "CU",
        kind = CarrierKind.CONVENIENCE,
        sweetTrackerCode = "46",
        trackingUrlTemplate = "https://www.cupost.co.kr/postbox/delivery/localResult.cupost?invoice_no={tracking}",
        smsKeywords = listOf("CU편의점택배", "CU택배", "CU POST", "CU포스트", "컵포스트"),
    )

    val gs25 = Carrier(
        id = ID_GS25,
        name = "GS25편의점택배",
        shortName = "GS25",
        kind = CarrierKind.CONVENIENCE,
        sweetTrackerCode = "24",
        trackingUrlTemplate = "https://www.cvsnet.co.kr/invoice/tracking.do?invoice_no={tracking}",
        smsKeywords = listOf("GS25편의점택배", "GS25택배", "GS Postbox", "GS포스트박스", "반값택배"),
    )

    val kd = Carrier(
        id = ID_KD,
        name = "경동택배",
        shortName = "경동",
        kind = CarrierKind.FREIGHT,
        sweetTrackerCode = "23",
        trackingUrlTemplate = "https://kdexp.com/newDeliverySearch.kd?barcode={tracking}",
        smsKeywords = listOf("경동택배", "경동화물", "경동"),
    )

    val daesin = Carrier(
        id = ID_DAESIN,
        name = "대신택배",
        shortName = "대신",
        kind = CarrierKind.FREIGHT,
        sweetTrackerCode = "22",
        trackingUrlTemplate = "https://www.ds3211.co.kr/freight/internalFreightSearch.ht?billno={tracking}",
        smsKeywords = listOf("대신택배", "대신화물"),
    )

    val dhl = Carrier(
        id = ID_DHL,
        name = "DHL",
        shortName = "DHL",
        kind = CarrierKind.GLOBAL,
        sweetTrackerCode = "13",
        trackingUrlTemplate = "https://www.dhl.com/kr-ko/home/tracking.html?tracking-id={tracking}",
        smsKeywords = listOf("DHL"),
    )

    val fedex = Carrier(
        id = ID_FEDEX,
        name = "FedEx",
        shortName = "FedEx",
        kind = CarrierKind.GLOBAL,
        sweetTrackerCode = "21",
        trackingUrlTemplate = "https://www.fedex.com/fedextrack/?trknbr={tracking}",
        smsKeywords = listOf("FedEx", "페덱스"),
    )

    val ups = Carrier(
        id = ID_UPS,
        name = "UPS",
        shortName = "UPS",
        kind = CarrierKind.GLOBAL,
        sweetTrackerCode = "14",
        trackingUrlTemplate = "https://www.ups.com/track?tracknum={tracking}",
        smsKeywords = listOf("UPS"),
        note = "1Z로 시작하는 18자리 번호로 조회돼요.",
    )

    val unipass = Carrier(
        id = ID_UNIPASS,
        name = "해외직구 (관세청 유니패스)",
        shortName = "유니패스",
        kind = CarrierKind.CUSTOMS,
        sweetTrackerCode = null,
        trackingUrlTemplate = UNIPASS_URL,
        smsKeywords = listOf("유니패스", "UNI-PASS", "관세청", "화물관리번호", "개인통관고유부호", "수입신고"),
        note = "화물관리번호 또는 운송장번호로 통관 진행 정보를 확인해요.",
    )

    /** 문자에 택배사 이름이 없을 때 쓰는 대체 항목 (쿠팡·알리·테무 등). */
    val other = Carrier(
        id = ID_OTHER,
        name = "택배사 미확인",
        shortName = "택배",
        kind = CarrierKind.OTHER,
        sweetTrackerCode = null,
        trackingUrlTemplate = "https://search.naver.com/search.naver?query={tracking}",
        smsKeywords = listOf("쿠팡", "알리익스프레스", "알리", "테무", "Temu", "AliExpress"),
        note = "문자에 택배사 이름이 없어요. 상세 조회에서 택배사를 확인해 주세요.",
    )

    /** 실제 조회 가능한 택배사 13곳 (카탈로그 순서). */
    val all: List<Carrier> = listOf(
        cj, hanjin, lotte, rosen, epost, cu, gs25, kd, daesin, dhl, fedex, ups, unipass,
    )

    /** 실제 택배사 + 대체 항목. */
    val allIncludingOther: List<Carrier> = all + other

    private val realCarriers: List<Carrier> = all
    private val otherCarriers: List<Carrier> = listOf(other)

    fun findByIdOrNull(id: String?): Carrier? = allIncludingOther.firstOrNull { it.id == id }

    fun byId(id: String?): Carrier = findByIdOrNull(id) ?: other

    /**
     * 운송장번호/문자에서 알파벳·숫자만 남기고 대문자로 바꾼다.
     * 예: "1234-5678-9012" → "123456789012", "1z 999aa1-0123456784" → "1Z999AA10123456784"
     */
    fun normalizeTrackingNumber(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw.trim()) {
            when {
                ch in '0'..'9' -> sb.append(ch)
                ch in 'a'..'z' -> sb.append(ch.uppercaseChar())
                ch in 'A'..'Z' -> sb.append(ch)
                else -> Unit
            }
        }
        return sb.toString()
    }

    private fun containsKeyword(text: String, keyword: String): Boolean {
        if (keyword.isBlank()) return false
        val asciiOnly = keyword.all { it.code < 128 && (it.isLetterOrDigit()) }
        if (asciiOnly && keyword.length <= 4) {
            val pattern = Regex("(?i)(?<![A-Za-z0-9])${Regex.escape(keyword)}(?![A-Za-z0-9])")
            return pattern.containsMatchIn(text)
        }
        return text.contains(keyword, ignoreCase = true)
    }

    /**
     * 문자 본문에서 택배사 이름을 찾는다. 실제 택배사 키워드를 먼저 보고(가장 긴 키워드 우선),
     * 없을 때만 쿠팡·알리·테무 같은 대체 키워드를 본다.
     */
    fun detectByKeyword(text: String): Carrier? {
        if (text.isBlank()) return null
        var best: Carrier? = null
        var bestLength = 0
        for (carrier in realCarriers) {
            for (keyword in carrier.smsKeywords) {
                if (keyword.length > bestLength && containsKeyword(text, keyword)) {
                    best = carrier
                    bestLength = keyword.length
                }
            }
        }
        if (best != null) return best
        for (carrier in otherCarriers) {
            for (keyword in carrier.smsKeywords) {
                if (containsKeyword(text, keyword)) return carrier
            }
        }
        return null
    }

    private val upsPattern = Regex("^1Z[0-9A-Z]{16}$")
    private val emsPattern = Regex("^[A-Z]{2}\\d{9}[A-Z]{2}$")
    private val lottePattern = Regex("^214[45]\\d{8}$")
    private val epostPattern = Regex("^6\\d{12}$")

    /**
     * 운송장번호 형식만으로 택배사를 추정한다. 확실한 형식(1Z…, EMS, 롯데 2144/2145, 우체국 6+13자리)만
     * 판별하고, 국내 택배사 일반 숫자(10~14자리)는 겹쳐서 null 을 돌려준다.
     */
    fun inferFromTracking(raw: String): Carrier? {
        val t = normalizeTrackingNumber(raw)
        if (t.isEmpty()) return null
        return when {
            upsPattern.matches(t) -> ups
            emsPattern.matches(t) -> epost
            lottePattern.matches(t) -> lotte
            epostPattern.matches(t) -> epost
            else -> null
        }
    }

    /** 운송장번호 형식 검사. 문제가 없으면 null, 있으면 사용자용 안내 문구. */
    fun validateTrackingNumber(raw: String, carrier: Carrier): String? {
        val t = normalizeTrackingNumber(raw)
        if (t.isBlank()) return "운송장번호를 입력해 주세요."
        if (carrier.id == ID_UNIPASS) {
            if (t.length !in 10..20) return "화물관리번호는 10~20자리예요. (지금 ${t.length}자리)"
            return null
        }
        val digitsOnly = t.all { it.isDigit() }
        if (digitsOnly) {
            if (t.length !in 10..14) return "운송장번호는 10~14자리 숫자예요. (지금 ${t.length}자리)"
            return null
        }
        if (t.length !in 8..24) return "운송장번호를 다시 확인해 주세요."
        return null
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    /** 택배사 공식 조회 URL. (유니패스는 고정 주소) */
    fun trackingUrl(carrier: Carrier, trackingNumber: String): String {
        val normalized = normalizeTrackingNumber(trackingNumber)
        return carrier.trackingUrlTemplate.replace("{tracking}", encode(normalized))
    }

    /** 유니패스 통관 진행 조회 페이지. */
    fun unipassUrl(): String = UNIPASS_URL

    /** 네이버 검색으로 "택배사 + 운송장번호" 조회 (공식 페이지가 막힐 때 보조). */
    fun naverSearchUrl(carrier: Carrier, trackingNumber: String): String {
        val query = encode("${carrier.name} ${normalizeTrackingNumber(trackingNumber)}")
        return "https://search.naver.com/search.naver?query=$query"
    }

    /** 국제 특송·해외직구처럼 유니패스 통관 조회를 함께 보여 줄 택배사인지. */
    fun needsUnipass(carrierId: String, customsNumber: String): Boolean =
        carrierId == ID_UNIPASS || customsNumber.isNotBlank() ||
            carrierId == ID_DHL || carrierId == ID_FEDEX || carrierId == ID_UPS
}
