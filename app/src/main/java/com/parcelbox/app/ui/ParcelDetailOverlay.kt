package com.parcelbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parcelbox.app.core.AutoCleanupPolicy
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.data.AppSettings
import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.data.parcelStatus
import com.parcelbox.app.ui.theme.ParcelColors
import com.parcelbox.app.util.Formatters

/** 배송 카드의 '상세 조회' — 상태 요약 · 실시간 조회(스마트택배) · 공식 페이지/유니패스 · 완료 · 삭제. */
@Composable
internal fun ParcelDetailOverlay(
    parcel: ParcelEntity,
    settings: AppSettings,
    busy: Boolean,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onOpenOfficial: () -> Unit,
    onOpenUnipass: () -> Unit,
    onRefresh: () -> Unit,
    onMarkDelivered: () -> Unit,
    onDelete: () -> Unit,
) {
    val carrier = CarrierCatalog.byId(parcel.carrierId)
    val status = parcel.parcelStatus
    val now = rememberNowTicker()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC000000))
                .clickable(onClick = onDismiss),
        )
        val shape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 16.dp)
                .fillMaxWidth()
                .heightIn(max = 700.dp)
                .clip(shape)
                .background(ParcelColors.Card)
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) { detectTapGestures(onTap = {}) }
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "상세 조회",
                    color = ParcelColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "닫기",
                    color = ParcelColors.TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ParcelColors.CardRaised)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                CarrierBadge(carrier)
                Spacer(Modifier.width(7.dp))
                StatusBadge(status)
                Spacer(Modifier.weight(1f))
                if (status == ParcelStatus.DELIVERED) {
                    val deliveredAt = parcel.deliveredAt
                    if (deliveredAt != null && settings.autoCleanupEnabled) {
                        Pill(text = AutoCleanupPolicy.deleteBadgeLabel(deliveredAt, now), color = ParcelColors.Warning)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = parcel.itemName.ifBlank { "${carrier.name} 택배" },
                color = ParcelColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${carrier.kind.label}" + if (carrier.note.isNotBlank()) " · ${carrier.note}" else "",
                color = ParcelColors.TextTertiary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ParcelColors.CardRaised)
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "운송장번호", color = ParcelColors.TextTertiary, fontSize = 10.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatTracking(parcel.trackingNumber),
                        color = ParcelColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                }
                ActionButton(
                    text = "복사",
                    onClick = onCopy,
                    accent = ParcelColors.Accent,
                    icon = ParcelIcons.Copy,
                )
            }

            Spacer(Modifier.height(12.dp))
            DetailLine(label = "현재 상태", value = status.label, valueColor = statusColor(status))
            val eventText = parcel.lastEventText.ifBlank { status.label }
            DetailLine(
                label = "최근 이벤트",
                value = eventText + if (parcel.lastEventAt > 0L) " · ${Formatters.formatDateTimeFull(parcel.lastEventAt)}" else "",
            )
            val deliveredAt = parcel.deliveredAt
            if (status == ParcelStatus.DELIVERED && deliveredAt != null) {
                DetailLine(label = "완료 시각", value = Formatters.formatDateTimeFull(deliveredAt))
                DetailLine(
                    label = "자동 삭제",
                    value = if (settings.autoCleanupEnabled) {
                        "${Formatters.formatDateTimeFull(AutoCleanupPolicy.deleteAfterMillis(deliveredAt))} 이후"
                    } else {
                        "자동 삭제 꺼짐"
                    },
                )
            }
            if (parcel.customsNumber.isNotBlank()) {
                DetailLine(label = "화물관리번호", value = parcel.customsNumber)
            }

            Spacer(Modifier.height(16.dp))
            if (settings.hasSweetTrackerKey && carrier.sweetTrackerCode != null) {
                ActionButton(
                    text = if (busy) "조회 중..." else "실시간 조회 (스마트택배)",
                    onClick = onRefresh,
                    enabled = !busy,
                    accent = ParcelColors.Accent,
                    filled = true,
                    icon = ParcelIcons.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "스마트택배 API로 최신 배송 상태를 받아 카드에 바로 반영해요.",
                    color = ParcelColors.TextTertiary,
                    fontSize = 10.5.sp,
                )
            } else {
                Text(
                    text = when {
                        !settings.hasSweetTrackerKey ->
                            "설정에서 스마트택배(SweetTracker) API 키를 입력하면 실시간 배송 상태를 갱신할 수 있어요."
                        else ->
                            "${carrier.name}은(는) 스마트택배 실시간 조회를 지원하지 않아요. 공식 페이지에서 확인해 주세요."
                    },
                    color = ParcelColors.TextTertiary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }

            Spacer(Modifier.height(12.dp))
            ActionButton(
                text = if (carrier.id == CarrierCatalog.ID_UNIPASS) {
                    "유니패스 통관 조회 열기"
                } else {
                    "${carrier.name} 공식 페이지 열기"
                },
                onClick = onOpenOfficial,
                accent = ParcelColors.Accent,
                icon = ParcelIcons.External,
                modifier = Modifier.fillMaxWidth(),
            )
            if (CarrierCatalog.needsUnipass(parcel.carrierId, parcel.customsNumber) &&
                carrier.id != CarrierCatalog.ID_UNIPASS
            ) {
                Spacer(Modifier.height(8.dp))
                ActionButton(
                    text = "유니패스 통관 조회",
                    onClick = onOpenUnipass,
                    accent = ParcelColors.Accent,
                    icon = ParcelIcons.External,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (status != ParcelStatus.DELIVERED) {
                Spacer(Modifier.height(14.dp))
                ActionButton(
                    text = "배송 완료로 표시",
                    onClick = onMarkDelivered,
                    accent = ParcelColors.Success,
                    filled = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "배송 완료로 표시하면 다음 날 00:00 이후 자동으로 정리돼요.",
                    color = ParcelColors.TextTertiary,
                    fontSize = 10.5.sp,
                )
            }

            Spacer(Modifier.height(16.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            ConfirmActionButton(
                text = "이 택배 삭제",
                confirmText = "한 번 더 누르면 삭제",
                accent = ParcelColors.Danger,
                onConfirm = onDelete,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
    valueColor: Color = ParcelColors.TextPrimary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            color = ParcelColors.TextTertiary,
            fontSize = 11.5.sp,
            modifier = Modifier.width(74.dp),
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f),
        )
    }
}
