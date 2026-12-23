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
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.data.AppSettings
import com.parcelbox.app.data.ParcelEntity
import com.parcelbox.app.permissions.PermissionStatus
import com.parcelbox.app.permissions.PermissionsManager
import com.parcelbox.app.permissions.PermissionsUiState
import com.parcelbox.app.ui.theme.ParcelColors

/** 배송중 탭 — 진행 중인 택배 카드 목록. */
@Composable
internal fun ActiveTab(
    parcels: List<ParcelEntity>,
    permissions: PermissionsUiState,
    settings: AppSettings,
    onOpenPermissions: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onMarkDelivered: (Long) -> Unit,
    onCopy: (String) -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onAdd: () -> Unit,
    onRescan: () -> Unit,
) {
    val now = rememberNowTicker()
    val smsPermissionsMissing = permissions.entries.any { entry ->
        (entry.id == PermissionsManager.ID_RECEIVE_SMS || entry.id == PermissionsManager.ID_READ_SMS) &&
            entry.status != PermissionStatus.GRANTED &&
            entry.status != PermissionStatus.NOT_APPLICABLE
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 104.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "배송중", color = ParcelColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(6.dp))
                Text(text = "${parcels.size}건", color = ParcelColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (smsPermissionsMissing && settings.smsAutoRegister) {
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "문자 택배 자동 등록",
                                color = ParcelColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "문자 권한을 허용하면 택배 문자가 올 때 자동으로 등록되고, 지난 30일 문자에서도 찾을 수 있어요.",
                                color = ParcelColors.TextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        ActionButton(
                            text = "권한 허용",
                            onClick = onOpenPermissions,
                            accent = ParcelColors.Accent,
                            filled = true,
                        )
                    }
                }
            }
        }

        if (parcels.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "배송중인 택배가 없어요",
                    description = "문자로 받은 택배는 자동으로 등록돼요.\n+ 버튼으로 운송장번호를 직접 추가할 수도 있어요.",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ActionButton(
                            text = "지난 문자 스캔",
                            onClick = onRescan,
                            accent = ParcelColors.Accent,
                            icon = ParcelIcons.Refresh,
                            modifier = Modifier.weight(1f),
                        )
                        ActionButton(
                            text = "택배 추가",
                            onClick = onAdd,
                            accent = ParcelColors.Accent,
                            filled = true,
                            icon = ParcelIcons.Plus,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        } else {
            items(parcels, key = { it.id }) { parcel ->
                val carrier = CarrierCatalog.byId(parcel.carrierId)
                ParcelCard(
                    parcel = parcel,
                    now = now,
                    autoCleanupEnabled = settings.autoCleanupEnabled,
                    onCopy = { onCopy(parcel.trackingNumber) },
                    onOpenDetail = { onOpenDetail(parcel.id) },
                    primaryLabel = "배송 완료",
                    onPrimary = { onMarkDelivered(parcel.id) },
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
        }
    }
}
