package com.parcelbox.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parcelbox.app.core.AutoCleanupPolicy
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.data.AppSettings
import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.ui.theme.ParcelColors

/** 완료됨 탭 — 배송완료 항목과 "다음 날 00:00 자동 삭제" 안내. */
@Composable
internal fun CompletedTab(
    parcels: List<ParcelEntity>,
    settings: AppSettings,
    onOpenDetail: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClearCompleted: () -> Unit,
    onCopy: (String) -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onRunCleanup: () -> Unit,
) {
    val now = rememberNowTicker()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 104.dp),
    ) {
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "배송 완료 다음 날 자동 삭제",
                        color = ParcelColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (settings.autoCleanupEnabled) {
                        Pill(text = "ON", color = ParcelColors.Success)
                    } else {
                        Pill(text = "OFF", color = ParcelColors.TextTertiary)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (settings.autoCleanupEnabled) {
                        "완료된 날 다음 날 00:00 이후 자동으로 정리돼요. 예: 12월 24일 완료 → 12월 25일 00:00 이후 삭제."
                    } else {
                        "자동 삭제가 꺼져 있어요. 설정 탭에서 켤 수 있어요."
                    },
                    color = ParcelColors.TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
                if (settings.autoCleanupEnabled && parcels.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    val dueNow = AutoCleanupPolicy.dueIds(parcels, now, autoCleanupEnabled = true).size
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (dueNow > 0) "지금 정리 대상 ${dueNow}건" else "완료 ${parcels.size}건 · 정리 대기",
                            color = ParcelColors.TextTertiary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f),
                        )
                        ActionButton(text = "지금 바로 정리", onClick = onRunCleanup, accent = ParcelColors.Accent)
                    }
                }
            }
        }

        if (parcels.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "완료된 택배가 없어요",
                    description = "배송 완료된 택배는 여기에 모이고,\n다음 날 00:00 이후 자동으로 정리돼요.",
                )
            }
        } else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "완료됨", color = ParcelColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Text(text = "${parcels.size}건", color = ParcelColors.Success, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            items(parcels, key = { it.id }) { parcel ->
                val carrier = CarrierCatalog.byId(parcel.carrierId)
                ParcelCard(
                    parcel = parcel,
                    now = now,
                    autoCleanupEnabled = settings.autoCleanupEnabled,
                    onCopy = { onCopy(parcel.trackingNumber) },
                    onOpenDetail = { onOpenDetail(parcel.id) },
                    primaryLabel = "삭제",
                    onPrimary = { onDelete(parcel.id) },
                    primaryDanger = true,
                    onUnipass = if (CarrierCatalog.needsUnipass(parcel.carrierId, parcel.customsNumber)) {
                        {
                            val title = if (parcel.carrierId == CarrierCatalog.ID_UNIPASS) {
                                "유니패스 통관 조회"
                            } else {
                                "${carrier.name} · 유니패스"
                            }
                            onOpenUrl(CarrierCatalog.unipassUrl(), title)
                        }
                    } else {
                        null
                    },
                )
            }
            item {
                ConfirmActionButton(
                    text = "완료 항목 전체 삭제",
                    confirmText = "한 번 더 누르면 전체 삭제",
                    accent = ParcelColors.Danger,
                    onConfirm = onClearCompleted,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
