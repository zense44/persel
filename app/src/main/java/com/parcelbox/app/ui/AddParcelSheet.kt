package com.parcelbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.core.ParcelSmsParser
import com.parcelbox.app.ui.theme.ParcelColors

/** + 버튼 수동 추가 시트 — 운송장번호 붙여넣기(택배사 자동 추정) · 문자 원문 자동 파싱. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddParcelSheet(
    viewModel: ParcelViewModel,
    onDismiss: () -> Unit,
) {
    var tracking by remember { mutableStateOf("") }
    var carrierId by remember { mutableStateOf(CarrierCatalog.ID_CJ) }
    var manualCarrier by remember { mutableStateOf(false) }
    var itemName by remember { mutableStateOf("") }
    var customsNumber by remember { mutableStateOf("") }
    var smsText by remember { mutableStateOf("") }
    var smsMessage by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val inferred = remember(tracking) { CarrierCatalog.inferFromTracking(tracking) }

    fun applySmsText() {
        val parsed = ParcelSmsParser.parse(smsText)
        if (parsed == null) {
            smsMessage = "택배 문자에서 운송장번호를 찾지 못했어요. 광고·인증 문자는 인식하지 않아요."
            return
        }
        tracking = parsed.trackingNumber
        carrierId = parsed.carrierId
        manualCarrier = true
        errorText = null
        if (parsed.itemName.isNotBlank()) itemName = parsed.itemName
        if (parsed.customsNumber.isNotBlank()) customsNumber = parsed.customsNumber
        val carrier = CarrierCatalog.byId(parsed.carrierId)
        smsMessage = buildString {
            append(carrier.name)
            append(" · ")
            append(parsed.status.label)
            if (parsed.itemName.isNotBlank()) {
                append(" · ")
                append(parsed.itemName)
            }
        }
    }

    fun submit() {
        val carrier = CarrierCatalog.byId(carrierId)
        val normalized = CarrierCatalog.normalizeTrackingNumber(tracking)
        val error = CarrierCatalog.validateTrackingNumber(normalized, carrier)
        if (error != null) {
            errorText = error
            return
        }
        errorText = null
        viewModel.addManual(carrier.id, normalized, itemName, customsNumber) { onDismiss() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC000000))
                .clickable(onClick = onDismiss),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(ParcelColors.Card)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) { detectTapGestures(onTap = {}) }
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "택배 추가",
                    color = ParcelColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ParcelColors.CardRaised)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ParcelIcons.Close,
                        contentDescription = "닫기",
                        tint = ParcelColors.TextSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "운송장번호를 붙여넣으면 택배사를 자동으로 추정해요. 문자 원문을 붙여넣어 한 번에 채울 수도 있어요.",
                color = ParcelColors.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(16.dp))

            SheetLabel("운송장번호")
            ParcelField(
                value = tracking,
                onValueChange = { new ->
                    tracking = new
                    errorText = null
                    smsMessage = null
                    if (!manualCarrier) {
                        CarrierCatalog.inferFromTracking(new)?.let { carrierId = it.id }
                    }
                },
                placeholder = "운송장번호 붙여넣기 (하이픈 있어도 돼요)",
                modifier = Modifier.fillMaxWidth(),
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
            )
            if (tracking.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        manualCarrier -> "선택한 택배사: ${CarrierCatalog.byId(carrierId).name}"
                        inferred != null -> "자동 추정: ${inferred.name}"
                        else -> "번호만으로는 택배사 판별이 어려울 때가 있어요. 아래에서 골라 주세요."
                    },
                    color = if (!manualCarrier && inferred != null) ParcelColors.Accent else ParcelColors.TextTertiary,
                    fontSize = 10.5.sp,
                )
            }

            Spacer(Modifier.height(14.dp))
            SheetLabel("택배사")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CarrierCatalog.allIncludingOther.forEach { carrier ->
                    TagChip(
                        label = if (carrier.id == CarrierCatalog.ID_OTHER) "미확인" else carrier.name,
                        selected = carrier.id == carrierId,
                        onClick = {
                            carrierId = carrier.id
                            manualCarrier = true
                        },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SheetLabel("품목명 (선택)")
            ParcelField(
                value = itemName,
                onValueChange = { itemName = it },
                placeholder = "예: 무선이어폰",
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(14.dp))
            SheetLabel("해외직구 화물관리번호 (선택)")
            ParcelField(
                value = customsNumber,
                onValueChange = { customsNumber = it },
                placeholder = "예: 123456789012345 (유니패스 조회용)",
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))

            SheetLabel("문자 원문 붙여넣기")
            ParcelField(
                value = smsText,
                onValueChange = {
                    smsText = it
                    smsMessage = null
                },
                placeholder = "택배 문자를 그대로 붙여넣으면 택배사·운송장번호·품목명·상태를 자동으로 채워요",
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                minHeight = 76.dp,
            )
            Spacer(Modifier.height(8.dp))
            ActionButton(
                text = "문자에서 자동 입력",
                onClick = { applySmsText() },
                accent = ParcelColors.Accent,
                filled = true,
                enabled = smsText.isNotBlank(),
                icon = ParcelIcons.Refresh,
                modifier = Modifier.fillMaxWidth(),
            )
            val currentSmsMessage = smsMessage
            if (currentSmsMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = currentSmsMessage,
                    color = if (tracking.isNotBlank()) ParcelColors.Accent else ParcelColors.TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }

            val currentError = errorText
            if (currentError != null) {
                Spacer(Modifier.height(10.dp))
                Text(text = currentError, color = ParcelColors.Danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionButton(
                    text = "취소",
                    onClick = onDismiss,
                    accent = ParcelColors.TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                ActionButton(
                    text = "추가하기",
                    onClick = { submit() },
                    accent = ParcelColors.Accent,
                    filled = true,
                    enabled = tracking.isNotBlank(),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text = text,
        color = ParcelColors.TextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun TagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) ParcelColors.AccentSoft else ParcelColors.CardRaised)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (selected) ParcelColors.Accent else ParcelColors.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}
