package com.parcelbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parcelbox.app.core.AutoCleanupPolicy
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.data.parcelStatus
import com.parcelbox.app.ui.theme.ParcelColors
import com.parcelbox.app.util.Formatters

/** 택배 한 건 카드 — 택배사 배지 · 상태 · 품목명 · 운송장번호 복사 · 최근 이벤트 · 액션 버튼. */
@Composable
internal fun ParcelCard(
    parcel: ParcelEntity,
    now: Long,
    autoCleanupEnabled: Boolean,
    onCopy: () -> Unit,
    onOpenDetail: () -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    primaryDanger: Boolean = false,
    onUnipass: (() -> Unit)? = null,
) {
    val carrier = CarrierCatalog.byId(parcel.carrierId)
    val status = parcel.parcelStatus
    val color = statusColor(status)
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ParcelColors.Card)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CarrierBadge(carrier)
            Spacer(Modifier.width(7.dp))
            StatusBadge(status)
            Spacer(Modifier.weight(1f))
            if (status == ParcelStatus.DELIVERED) {
                val deliveredAt = parcel.deliveredAt
                if (deliveredAt != null) {
                    if (autoCleanupEnabled) {
                        Pill(text = AutoCleanupPolicy.deleteBadgeLabel(deliveredAt, now), color = ParcelColors.Warning)
                    } else {
                        Pill(text = "자동 삭제 꺼짐", color = ParcelColors.TextTertiary)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = parcel.itemName.ifBlank { "${carrier.name} 택배" },
            color = ParcelColors.TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(11.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ParcelColors.CardRaised)
                .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "운송장번호", color = ParcelColors.TextTertiary, fontSize = 10.sp)
                Spacer(Modifier.height(1.dp))
                Text(
                    text = Formatters.formatTracking(parcel.trackingNumber),
                    color = ParcelColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onCopy)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ParcelIcons.Copy,
                    contentDescription = "운송장번호 복사",
                    tint = ParcelColors.Accent,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(text = "복사", color = ParcelColors.Accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(10.dp))
        val eventText = parcel.lastEventText.ifBlank { status.label }
        val eventTime = Formatters.formatDateTime(parcel.lastEventAt, now)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (eventTime.isBlank()) eventText else "$eventText · $eventTime",
                color = ParcelColors.TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionButton(
                text = "상세 조회",
                onClick = onOpenDetail,
                accent = ParcelColors.Accent,
                icon = ParcelIcons.ChevronRight,
                iconAtEnd = true,
                modifier = Modifier.weight(1f),
            )
            ActionButton(
                text = primaryLabel,
                onClick = onPrimary,
                accent = if (primaryDanger) ParcelColors.Danger else ParcelColors.Success,
                modifier = Modifier.weight(1f),
            )
        }
        if (onUnipass != null) {
            Spacer(Modifier.height(8.dp))
            ActionButton(
                text = "유니패스 통관 조회",
                onClick = onUnipass,
                accent = ParcelColors.Accent,
                icon = ParcelIcons.External,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
