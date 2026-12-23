package com.parcelbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.data.isCompleted
import com.parcelbox.app.ui.theme.ParcelColors
import com.parcelbox.app.util.copyToClipboard
import kotlinx.coroutines.delay

private enum class ParcelTab(val label: String) {
    ACTIVE("배송중"),
    COMPLETED("완료됨"),
    SETTINGS("설정"),
}

@Composable
fun MainScreen(viewModel: ParcelViewModel = viewModel()) {
    val parcels by viewModel.parcels.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val scanResult by viewModel.scanResult.collectAsStateWithLifecycle()
    val busyId by viewModel.busyTrackingId.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(ParcelTab.ACTIVE) }
    var showPermissions by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var webUrl by remember { mutableStateOf<String?>(null) }
    var webTitle by remember { mutableStateOf("") }

    val context = LocalContext.current

    // 권한 상태는 앱으로 돌아올 때(ON_RESUME)마다 자동 새로고침한다.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(notice?.id) {
        if (notice != null) {
            delay(4500L)
            viewModel.dismissNotice()
        }
    }

    val activeParcels = parcels.filter { !it.isCompleted }
    val completedParcels = parcels.filter { it.isCompleted }

    val onCopy: (String) -> Unit = { text ->
        copyToClipboard(context, "운송장번호", text)
        viewModel.showMessage("운송장번호를 복사했어요")
    }
    val onOpenUrl: (String, String) -> Unit = { url, title ->
        webUrl = url
        webTitle = title
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ParcelColors.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Header(
                permissionsMissing = permissions.hasMissing,
                missingCount = permissions.missingCount,
                onOpenPermissions = { showPermissions = true },
            )
            val currentNotice = notice
            if (currentNotice != null) {
                Spacer(Modifier.height(10.dp))
                NoticeBar(notice = currentNotice, onDismiss = viewModel::dismissNotice)
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (tab) {
                    ParcelTab.ACTIVE -> ActiveTab(
                        parcels = activeParcels,
                        permissions = permissions,
                        settings = settings,
                        onOpenPermissions = { showPermissions = true },
                        onOpenDetail = { detailId = it },
                        onMarkDelivered = viewModel::markDelivered,
                        onCopy = onCopy,
                        onOpenUrl = onOpenUrl,
                        onAdd = { showAddSheet = true },
                        onRescan = viewModel::rescanRecentSms,
                    )
                    ParcelTab.COMPLETED -> CompletedTab(
                        parcels = completedParcels,
                        settings = settings,
                        onOpenDetail = { detailId = it },
                        onDelete = viewModel::deleteParcel,
                        onClearCompleted = viewModel::clearCompleted,
                        onCopy = onCopy,
                        onOpenUrl = onOpenUrl,
                        onRunCleanup = viewModel::runCleanupNow,
                    )
                    ParcelTab.SETTINGS -> SettingsTab(
                        settings = settings,
                        permissions = permissions,
                        scanResult = scanResult,
                        completedCount = completedParcels.size,
                        onSmsAutoRegister = viewModel::setSmsAutoRegister,
                        onAutoCleanup = viewModel::setAutoCleanupEnabled,
                        onRunCleanup = viewModel::runCleanupNow,
                        onSaveKey = viewModel::saveSweetTrackerKey,
                        onClearKey = viewModel::clearSweetTrackerKey,
                        onRescan = viewModel::rescanRecentSms,
                        onOpenPermissions = { showPermissions = true },
                        onClearCompleted = viewModel::clearCompleted,
                    )
                }

                if (tab != ParcelTab.SETTINGS) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 16.dp)
                            .size(58.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ParcelColors.Accent)
                            .clickable { showAddSheet = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ParcelIcons.Plus,
                            contentDescription = "택배 추가",
                            tint = ParcelColors.OnAccent,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            BottomNav(current = tab, onSelect = { tab = it })
            Spacer(Modifier.height(10.dp))
        }

        if (showPermissions) {
            PermissionsOverlay(viewModel = viewModel, onDismiss = { showPermissions = false })
        }
        if (showAddSheet) {
            AddParcelSheet(viewModel = viewModel, onDismiss = { showAddSheet = false })
        }

        val detailParcel = detailId?.let { id -> parcels.firstOrNull { it.id == id } }
        if (detailParcel != null) {
            val carrier = CarrierCatalog.byId(detailParcel.carrierId)
            ParcelDetailOverlay(
                parcel = detailParcel,
                settings = settings,
                busy = busyId == detailParcel.id,
                onDismiss = { detailId = null },
                onCopy = { onCopy(detailParcel.trackingNumber) },
                onOpenOfficial = {
                    onOpenUrl(
                        CarrierCatalog.trackingUrl(carrier, detailParcel.trackingNumber),
                        if (carrier.id == CarrierCatalog.ID_UNIPASS) "유니패스 통관 조회" else "${carrier.name} 공식 조회",
                    )
                },
                onOpenUnipass = { onOpenUrl(CarrierCatalog.unipassUrl(), "유니패스 통관 조회") },
                onRefresh = { viewModel.refreshTracking(detailParcel.id) },
                onMarkDelivered = { viewModel.markDelivered(detailParcel.id) },
                onDelete = {
                    viewModel.deleteParcel(detailParcel.id)
                    detailId = null
                },
            )
        }

        val currentUrl = webUrl
        if (currentUrl != null) {
            WebViewOverlay(
                url = currentUrl,
                title = webTitle,
                onDismiss = { webUrl = null },
            )
        }
    }
}

@Composable
private fun Header(
    permissionsMissing: Boolean,
    missingCount: Int,
    onOpenPermissions: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ParcelColors.AccentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ParcelIcons.Box,
                contentDescription = null,
                tint = ParcelColors.Accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "택배함",
                color = ParcelColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = "문자로 자동 등록 · 배송완료 다음 날 정리",
                color = ParcelColors.TextTertiary,
                fontSize = 10.5.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        val badgeColor = if (permissionsMissing) ParcelColors.Warning else ParcelColors.Success
        val badgeText = if (permissionsMissing) "권한 필요 $missingCount" else "권한 OK"
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(badgeColor.copy(alpha = 0.14f))
                .clickable(onClick = onOpenPermissions)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ParcelIcons.Shield,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = badgeText,
                color = badgeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NoticeBar(notice: Notice, onDismiss: () -> Unit) {
    val color = if (notice.isError) ParcelColors.Danger else ParcelColors.Accent
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = notice.text,
            color = ParcelColors.TextPrimary,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "닫기",
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun BottomNav(current: ParcelTab, onSelect: (ParcelTab) -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ParcelColors.Card)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ParcelTab.entries.forEach { item ->
            val selected = item == current
            val icon: ImageVector = when (item) {
                ParcelTab.ACTIVE -> ParcelIcons.Truck
                ParcelTab.COMPLETED -> ParcelIcons.CheckCircle
                ParcelTab.SETTINGS -> ParcelIcons.Settings
            }
            val tint = if (selected) ParcelColors.Accent else ParcelColors.TextTertiary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(17.dp))
                    .background(if (selected) ParcelColors.CardRaised else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.label,
                    tint = tint,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.label,
                    color = if (selected) ParcelColors.TextPrimary else ParcelColors.TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}
