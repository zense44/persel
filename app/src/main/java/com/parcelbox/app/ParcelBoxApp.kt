package com.parcelbox.app

import android.app.Application
import android.content.Context
import com.parcelbox.app.api.SweetTrackerClient
import com.parcelbox.app.data.ParcelDatabase
import com.parcelbox.app.data.ParcelRepository
import com.parcelbox.app.data.SettingsRepository
import com.parcelbox.app.notification.ParcelNotifier
import com.parcelbox.app.permissions.PermissionsManager
import com.parcelbox.app.sms.RecentSmsScanner
import com.parcelbox.app.work.CleanupScheduler

/** 수동 DI 컨테이너 — 작은 앱이라 DI 프레임워크 없이 구성한다. */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val database: ParcelDatabase = ParcelDatabase.getInstance(appContext)
    val repository: ParcelRepository = ParcelRepository(database.parcelDao())
    val permissionsManager: PermissionsManager = PermissionsManager(appContext)
    val recentSmsScanner: RecentSmsScanner = RecentSmsScanner(appContext)
    val sweetTrackerClient: SweetTrackerClient = SweetTrackerClient()
    val cleanupScheduler: CleanupScheduler = CleanupScheduler(appContext)
    val notifier: ParcelNotifier = ParcelNotifier(appContext)
}

class ParcelBoxApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.ensureChannel()
    }
}
