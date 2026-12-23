package com.parcelbox.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parcelbox.app.permissions.PermissionKind
import com.parcelbox.app.permissions.PermissionStatus
import com.parcelbox.app.permissions.PermissionsUiState
import com.parcelbox.app.ui.theme.ParcelColors

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun openAppDetails(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openNotificationListenerSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
private fun rememberPermissionRequester(viewModel: ParcelViewModel): (List<String>) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results: Map<String, Boolean> ->
        val activity = context.findActivity()
        val rationale = results.keys.associateWith { permission ->
            activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
        viewModel.onPermissionResults(results, rationale)
    }
    return remember(launcher, viewModel) {
        { permissions: List<String> ->
            if (permissions.isEmpty()) {
                viewModel.refreshPermissions()
            } else {
                launcher.launch(permissions.toTypedArray())
            }
        }
    }
}

/**
 * 앱 내 권한 관리 화면 (중앙 모달).
 * 문자 수신 / 문자 읽기 / 알림 / 알림 접근(선택) + Android 13+ "제한된 설정 허용" 안내.
 */
@Composable
internal fun PermissionsOverlay(viewModel: ParcelViewModel, onDismiss: () -> Unit) {
    val state by viewModel.permissions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val request = rememberPermissionRequester(viewModel)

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
                    text = "권한 관리",
                    color = ParcelColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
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
            Spacer(Modifier.height(6.dp))
            Text(
                text = "허용한 뒤 돌아오면 상태가 자동으로 새로고침돼요. 두 번 거부해 '설정에서 허용' 상태가 되면 앱 설정 화면으로 이동해요.",
                color = ParcelColors.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(12.dp))

            PermissionListContent(
                state = state,
                onRequest = request,
                onOpenSettings = { openAppDetails(context) },
                onOpenListenerSettings = { openNotificationListenerSettings(context) },
                onRefresh = viewModel::refreshPermissions,
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(Modifier.height(14.dp))
                SectionCard(
                    title = "Android 13+ 제한된 설정 허용",
                    subtitle = "직접 설치한 APK는 '알림 접근'을 켤 때 제한된 설정에 막힐 수 있어요. 알림 접근 목록에 택배함이 보이지 않거나 회색으로 막혀 있으면 아래 순서대로 해 주세요.",
                ) {
                    GuidanceStep(number = "1", text = "아래 '앱 정보 열기'를 누르세요.")
                    GuidanceStep(number = "2", text = "오른쪽 위 ⋮ 를 누르고 '제한된 설정 허용'을 선택하세요.")
                    GuidanceStep(number = "3", text = "'알림 접근 설정 열기'에서 택배함을 켜 주세요.")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ActionButton(
                            text = "앱 정보 열기",
                            onClick = { openAppDetails(context) },
                            accent = ParcelColors.Accent,
                            modifier = Modifier.weight(1f),
                        )
                        ActionButton(
                            text = "알림 접근 설정 열기",
                            onClick = { openNotificationListenerSettings(context) },
                            accent = ParcelColors.Accent,
                            filled = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PermissionListContent(
    state: PermissionsUiState,
    onRequest: (List<String>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Pill(
            text = if (state.hasMissing) "필요 ${state.missingCount}개" else "필수 모두 허용",
            color = if (state.hasMissing) ParcelColors.Warning else ParcelColors.Success,
        )
        Spacer(Modifier.width(6.dp))
        val grantedCount = state.entries.count { it.status == PermissionStatus.GRANTED }
        Text(
            text = "허용 $grantedCount / ${state.entries.size} 항목",
            color = ParcelColors.TextTertiary,
            fontSize = 10.5.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "새로고침",
            color = ParcelColors.Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onRefresh)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
    Spacer(Modifier.height(10.dp))
    val canRequestAll = state.runtimePermissionsToRequest.isNotEmpty()
    ActionButton(
        text = if (canRequestAll) "권한 모두 허용" else "필수 권한 허용됨",
        onClick = { onRequest(state.runtimePermissionsToRequest) },
        enabled = canRequestAll,
        accent = ParcelColors.Accent,
        filled = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "한 번에 남은 필수 권한을 요청해요. 개별 허용은 아래 항목의 버튼을 눌러 주세요.",
        color = ParcelColors.TextTertiary,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
    )
    Spacer(Modifier.height(12.dp))

    state.entries.forEach { entry ->
        val itemShape = RoundedCornerShape(18.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(itemShape)
                .background(ParcelColors.CardRaised)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    color = ParcelColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = entry.description,
                    color = ParcelColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
            Spacer(Modifier.width(10.dp))
            when (entry.status) {
                PermissionStatus.GRANTED -> Pill(text = "허용됨", color = ParcelColors.Success)
                PermissionStatus.NOT_APPLICABLE -> Pill(text = "해당 없음", color = ParcelColors.TextTertiary)
                PermissionStatus.PERMANENTLY_DENIED -> ActionButton(
                    text = "설정에서 허용",
                    onClick = onOpenSettings,
                    accent = ParcelColors.Warning,
                )
                PermissionStatus.MISSING -> when (entry.kind) {
                    PermissionKind.NOTIFICATION_LISTENER -> ActionButton(
                        text = "켜기",
                        onClick = onOpenListenerSettings,
                        accent = ParcelColors.Accent,
                        filled = true,
                    )
                    PermissionKind.RUNTIME -> ActionButton(
                        text = "허용",
                        onClick = { onRequest(entry.permissions) },
                        accent = ParcelColors.Accent,
                        filled = true,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun GuidanceStep(number: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(ParcelColors.AccentSoft)
                .padding(horizontal = 7.dp, vertical = 2.dp),
        ) {
            Text(text = number, color = ParcelColors.Accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            color = ParcelColors.TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            modifier = Modifier.weight(1f),
        )
    }
}
