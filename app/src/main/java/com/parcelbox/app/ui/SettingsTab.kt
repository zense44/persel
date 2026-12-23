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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parcelbox.app.data.AppSettings
import com.parcelbox.app.permissions.PermissionStatus
import com.parcelbox.app.permissions.PermissionsUiState
import com.parcelbox.app.ui.theme.ParcelColors

/** 설정 탭 — 문자 자동 등록 · 자동 삭제 · 스마트택배 API 키 · 문자 스캔 · 권한 관리 · 완료 전체 삭제. */
@Composable
internal fun SettingsTab(
    settings: AppSettings,
    permissions: PermissionsUiState,
    scanResult: String?,
    completedCount: Int,
    onSmsAutoRegister: (Boolean) -> Unit,
    onAutoCleanup: (Boolean) -> Unit,
    onRunCleanup: () -> Unit,
    onSaveKey: (String) -> Unit,
    onClearKey: () -> Unit,
    onRescan: () -> Unit,
    onOpenPermissions: () -> Unit,
    onClearCompleted: () -> Unit,
) {
    var keyEditing by remember { mutableStateOf(!settings.hasSweetTrackerKey) }
    var keyInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            SectionCard(
                title = "문자 자동 등록",
                subtitle = "택배 문자가 오면 택배사·운송장번호·상태를 읽어 자동으로 등록해요. 카카오톡 알림톡은 '알림 접근'을 허용하면 인식해요.",
            ) {
                ToggleRow(
                    title = "문자 자동 등록",
                    description = if (settings.smsAutoRegister) {
                        "켜짐 · 새 택배 문자가 오면 바로 등록돼요"
                    } else {
                        "꺼짐 · 문자로는 자동 등록하지 않아요"
                    },
                    checked = settings.smsAutoRegister,
                    onCheckedChange = onSmsAutoRegister,
                )
            }
        }

        item {
            SectionCard(
                title = "배송 완료 다음 날 자동 삭제",
                subtitle = "배송 완료로 바뀐 날의 다음 날 00:00(한국 시간) 이후 자동으로 지워요. 완료 항목 ${completedCount}건.",
            ) {
                ToggleRow(
                    title = "자동 삭제",
                    description = if (settings.autoCleanupEnabled) {
                        "켜짐 · 완료된 택배는 다음 날 00:00 이후 정리돼요"
                    } else {
                        "꺼짐 · 완료된 택배가 계속 남아요"
                    },
                    checked = settings.autoCleanupEnabled,
                    onCheckedChange = onAutoCleanup,
                )
                Spacer(Modifier.height(10.dp))
                ActionButton(
                    text = "지금 바로 정리",
                    onClick = onRunCleanup,
                    accent = ParcelColors.Accent,
                    filled = true,
                    enabled = settings.autoCleanupEnabled,
                    icon = ParcelIcons.Trash,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            SectionCard(
                title = "스마트택배(SweetTracker) API 키",
                subtitle = "선택 사항. 입력하면 '상세 조회'에서 실시간 배송 상태를 JSON으로 갱신해요. 키는 이 기기에만 저장되고 화면에는 마지막 4자리만 보여요.",
            ) {
                if (settings.hasSweetTrackerKey && !keyEditing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = settings.maskedSweetTrackerKey.ifBlank { "••••" },
                            color = ParcelColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        ActionButton(
                            text = "변경",
                            onClick = {
                                keyEditing = true
                                keyInput = ""
                            },
                            accent = ParcelColors.Accent,
                        )
                        Spacer(Modifier.width(6.dp))
                        ActionButton(
                            text = "삭제",
                            onClick = {
                                onClearKey()
                                keyEditing = true
                                keyInput = ""
                            },
                            accent = ParcelColors.Danger,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "저장됨 · 실시간 조회를 사용할 수 있어요",
                        color = ParcelColors.Success,
                        fontSize = 11.sp,
                    )
                } else {
                    ParcelField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        placeholder = "스마트택배 API 키 붙여넣기",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardType = KeyboardType.Text,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionButton(
                            text = "저장",
                            onClick = {
                                onSaveKey(keyInput)
                                if (keyInput.isNotBlank()) {
                                    keyEditing = false
                                    keyInput = ""
                                }
                            },
                            accent = ParcelColors.Accent,
                            filled = true,
                            enabled = keyInput.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        )
                        if (settings.hasSweetTrackerKey) {
                            ActionButton(
                                text = "취소",
                                onClick = {
                                    keyEditing = false
                                    keyInput = ""
                                },
                                accent = ParcelColors.TextSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "지난 문자 스캔",
                subtitle = "최근 30일 문자에서 택배 운송장번호를 찾아 한 번에 등록해요. 같은 운송장은 자동으로 합쳐요.",
            ) {
                ActionButton(
                    text = "최근 30일 다시 스캔",
                    onClick = onRescan,
                    accent = ParcelColors.Accent,
                    filled = true,
                    icon = ParcelIcons.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!scanResult.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = scanResult,
                        color = ParcelColors.TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        item {
            SectionCard(
                title = "권한 관리",
                subtitle = "문자 수신 · 문자 읽기 · 알림 · 알림 접근(선택)을 앱 안에서 한 번에 관리해요.",
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val grantedCount = permissions.entries.count { it.status == PermissionStatus.GRANTED }
                    Pill(
                        text = if (permissions.hasMissing) "필요 ${permissions.missingCount}개" else "필수 모두 허용",
                        color = if (permissions.hasMissing) ParcelColors.Warning else ParcelColors.Success,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "허용 $grantedCount / ${permissions.entries.size} 항목",
                        color = ParcelColors.TextTertiary,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                    )
                    ActionButton(text = "권한 설정", onClick = onOpenPermissions, accent = ParcelColors.Accent)
                }
            }
        }

        item {
            SectionCard(
                title = "완료 항목 전체 삭제",
                subtitle = "배송 완료된 택배 ${completedCount}건을 지금 바로 지워요.",
            ) {
                ConfirmActionButton(
                    text = "완료 항목 전체 삭제",
                    confirmText = "한 번 더 누르면 전체 삭제",
                    accent = ParcelColors.Danger,
                    onConfirm = onClearCompleted,
                    enabled = completedCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            Text(
                text = "택배함 · v1.0.0 (1)\n진우님 전용 독립 Android 앱",
                color = ParcelColors.TextTertiary,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
