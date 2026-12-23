package com.parcelbox.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.parcelbox.app.ParcelBoxApp

/** WorkManager 주기 작업: 배송완료 다음 날 00:00 이 지난 택배를 정리한다. */
class AutoCleanupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ParcelBoxApp ?: return Result.success()
        val enabled = app.container.settingsRepository.current().autoCleanupEnabled
        return runCatching {
            app.container.repository.runAutoCleanup(enabled)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
