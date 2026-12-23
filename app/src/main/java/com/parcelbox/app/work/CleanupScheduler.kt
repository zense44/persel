package com.parcelbox.app.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.parcelbox.app.core.AutoCleanupPolicy
import java.util.concurrent.TimeUnit

/**
 * 자동 삭제 WorkManager 예약.
 * - 6시간마다 반복 + 첫 실행은 다음 자정(Asia/Seoul)에 맞춰 지연 → 자정 직후 한 번, 이후 6시간 간격
 * - 앱을 다시 열 때마다 KEEP 으로 불러도 기존 예약을 유지한다
 */
class CleanupScheduler(context: Context) {
    private val appContext: Context = context.applicationContext

    fun ensureScheduled(now: Long = System.currentTimeMillis()) {
        val request = PeriodicWorkRequestBuilder<AutoCleanupWorker>(
            6L, TimeUnit.HOURS,
            15L, TimeUnit.MINUTES,
        )
            .setInitialDelay(AutoCleanupPolicy.millisUntilNextMidnight(now), TimeUnit.MILLISECONDS)
            .addTag(TAG_AUTO_CLEANUP)
            .build()
        runCatching {
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    companion object {
        const val WORK_NAME = "parcel_box_auto_cleanup"
        const val TAG_AUTO_CLEANUP = "auto_cleanup"
    }
}
