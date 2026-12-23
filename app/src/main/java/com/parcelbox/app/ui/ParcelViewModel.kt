package com.parcelbox.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.parcelbox.app.ParcelBoxApp
import com.parcelbox.app.core.CarrierCatalog
import com.parcelbox.app.core.ParcelSmsParser
import com.parcelbox.app.data.AppSettings
import com.parcelbox.app.data.ParcelRepository
import com.parcelbox.app.data.TrackingResult
import com.parcelbox.app.data.UpsertOutcome
import com.parcelbox.app.data.parcelStatus
import com.parcelbox.app.permissions.PermissionsUiState
import com.parcelbox.app.util.Secrets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Notice(val id: Long = System.nanoTime(), val text: String, val isError: Boolean = false)

class ParcelViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as ParcelBoxApp).container
    private val repository = container.repository
    private val settingsRepository = container.settingsRepository

    val settings: StateFlow<AppSettings> = settingsRepository.settings
    val permissions: StateFlow<PermissionsUiState> = container.permissionsManager.state
    val parcels: StateFlow<List<com.parcelbox.app.data.ParcelEntity>> = repository.parcels.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList(),
    )

    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    private val _busyTrackingId = MutableStateFlow<Long?>(null)
    val busyTrackingId: StateFlow<Long?> = _busyTrackingId.asStateFlow()

    private val _scanResult = MutableStateFlow<String?>(null)
    val scanResult: StateFlow<String?> = _scanResult.asStateFlow()

    init {
        container.cleanupScheduler.ensureScheduled()
        // 앱 실행 시 즉시 정리: 배송완료 다음 날 00:00 이 지난 항목 삭제
        viewModelScope.launch {
            val removed = repository.runAutoCleanup(settingsRepository.current().autoCleanupEnabled)
            if (removed > 0) {
                _notice.value = Notice(text = "배송 완료된 택배 ${removed}건을 자동 정리했어요")
            }
        }
    }

    // ----- 권한 -----
    fun refreshPermissions() {
        container.permissionsManager.refresh()
    }

    fun onPermissionResults(results: Map<String, Boolean>, shouldShowRationale: Map<String, Boolean>) {
        container.permissionsManager.onPermissionResults(results, shouldShowRationale)
    }

    // ----- 안내 -----
    fun showMessage(text: String, isError: Boolean = false) {
        _notice.value = Notice(text = text, isError = isError)
    }

    fun dismissNotice() {
        _notice.value = null
    }

    // ----- 설정 -----
    fun setSmsAutoRegister(enabled: Boolean) {
        settingsRepository.setSmsAutoRegister(enabled)
        showMessage(if (enabled) "문자 자동 등록을 켰어요" else "문자 자동 등록을 껐어요")
    }

    fun setAutoCleanupEnabled(enabled: Boolean) {
        settingsRepository.setAutoCleanupEnabled(enabled)
        showMessage(
            if (enabled) "배송 완료 다음 날 자동 삭제를 켰어요"
            else "자동 삭제를 껐어요. 완료된 택배가 그대로 남아요"
        )
        if (enabled) {
            viewModelScope.launch {
                val removed = repository.runAutoCleanup(true)
                if (removed > 0) showMessage("삭제 대상이던 택배 ${removed}건을 정리했어요")
            }
        }
    }

    fun saveSweetTrackerKey(raw: String) {
        val key = raw.trim()
        if (key.isEmpty()) {
            showMessage("API 키를 입력해 주세요", isError = true)
            return
        }
        settingsRepository.setSweetTrackerKey(key)
        showMessage("스마트택배 API 키를 저장했어요 (${Secrets.mask(key)})")
    }

    fun clearSweetTrackerKey() {
        settingsRepository.setSweetTrackerKey("")
        showMessage("스마트택배 API 키를 삭제했어요")
    }

    // ----- 추가 -----
    fun addManual(
        carrierId: String,
        rawTracking: String,
        itemName: String,
        customsNumber: String,
        onDone: () -> Unit,
    ) {
        val carrier = CarrierCatalog.byId(carrierId)
        val tracking = CarrierCatalog.normalizeTrackingNumber(rawTracking)
        val error = CarrierCatalog.validateTrackingNumber(tracking, carrier)
        if (error != null) {
            showMessage(error, isError = true)
            return
        }
        viewModelScope.launch {
            val outcome = repository.addManual(carrier.id, tracking, itemName, customsNumber)
            when (outcome) {
                UpsertOutcome.ADDED -> {
                    showMessage("${carrier.name} ${tracking} 등록했어요")
                    onDone()
                }
                UpsertOutcome.UPDATED -> {
                    showMessage("이미 등록된 운송장이에요. 정보를 업데이트했어요")
                    onDone()
                }
                UpsertOutcome.UNCHANGED -> {
                    showMessage("이미 등록된 운송장이에요")
                    onDone()
                }
            }
        }
    }

    fun addFromRawSms(rawText: String, onDone: () -> Unit) {
        val parsed = ParcelSmsParser.parse(rawText)
        if (parsed == null) {
            showMessage("문자에서 택배 운송장번호를 찾지 못했어요", isError = true)
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val outcome = repository.upsertParsed(
                parsed = parsed,
                source = ParcelRepository.SOURCE_MANUAL,
                eventTime = now,
                now = now,
            )
            val carrier = CarrierCatalog.byId(parsed.carrierId)
            val label = parsed.itemName.ifBlank { parsed.trackingNumber }
            showMessage("${carrier.name} · ${parsed.status.label} · $label")
            if (outcome != UpsertOutcome.UNCHANGED) onDone()
        }
    }

    // ----- 상태 변경 -----
    fun markDelivered(id: Long) {
        viewModelScope.launch {
            val ok = repository.markDelivered(id)
            showMessage(
                if (ok) "배송 완료로 표시했어요. 다음 날 00:00 이후 자동 삭제돼요"
                else "이미 배송 완료된 택배예요"
            )
        }
    }

    fun deleteParcel(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
            showMessage("택배를 삭제했어요")
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            val removed = repository.clearCompleted()
            showMessage(if (removed > 0) "완료된 택배 ${removed}건을 삭제했어요" else "삭제할 완료 항목이 없어요")
        }
    }

    fun runCleanupNow() {
        viewModelScope.launch {
            if (!settingsRepository.current().autoCleanupEnabled) {
                showMessage("자동 삭제가 꺼져 있어요. 먼저 자동 삭제를 켜 주세요", isError = true)
                return@launch
            }
            val removed = repository.runAutoCleanup(true)
            showMessage(if (removed > 0) "삭제 예정인 택배 ${removed}건을 정리했어요" else "지금 정리할 택배가 없어요")
        }
    }

    // ----- 지난 문자 스캔 -----
    fun rescanRecentSms() {
        if (!container.recentSmsScanner.hasReadSmsPermission()) {
            showMessage("문자 읽기 권한을 허용하면 최근 30일 택배 문자를 찾을 수 있어요", isError = true)
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val messages = container.recentSmsScanner.scanRecent(days = 30)
                repository.importScannedSms(messages)
            }
            val text = when {
                result.parsed == 0 -> "최근 30일 문자에서 택배 운송장을 찾지 못했어요"
                result.added == 0 && result.updated == 0 ->
                    "택배 문자 ${result.parsed}건을 확인했어요. 모두 이미 등록된 택배예요"
                else -> "택배 문자 ${result.parsed}건 확인 · 새로 ${result.added}건 · 업데이트 ${result.updated}건"
            }
            _scanResult.value = text
            showMessage(text, isError = result.parsed == 0)
        }
    }

    // ----- 스마트택배 실시간 조회 -----
    fun refreshTracking(id: Long) {
        val entity = parcels.value.firstOrNull { it.id == id } ?: return
        val carrier = CarrierCatalog.byId(entity.carrierId)
        val key = settingsRepository.current().sweetTrackerKey
        if (key.isBlank()) {
            showMessage("설정에서 스마트택배 API 키를 입력하면 실시간 조회가 돼요", isError = true)
            return
        }
        if (carrier.sweetTrackerCode == null) {
            showMessage("${carrier.name}은(는) 스마트택배 실시간 조회를 지원하지 않아요. 공식 페이지에서 확인해 주세요", isError = true)
            return
        }
        if (_busyTrackingId.value == id) return
        _busyTrackingId.value = id
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                container.sweetTrackerClient.fetch(key, carrier, entity.trackingNumber)
            }
            when (result) {
                is TrackingResult.Success -> {
                    repository.applySnapshot(id, result.snapshot)
                    val event = result.snapshot.lastDescription.ifBlank { result.snapshot.status.label }
                    showMessage("${carrier.name} · ${result.snapshot.status.label} · $event")
                }
                is TrackingResult.Failure -> showMessage(result.message, isError = true)
            }
            _busyTrackingId.value = null
        }
    }

    fun statusOf(entity: com.parcelbox.app.data.ParcelEntity) = entity.parcelStatus
}
