package com.jiating.caidan

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.data.local.MealDatabase
import com.jiating.caidan.domain.WeekSelection
import com.jiating.caidan.notifications.MealReminderScheduler
import com.jiating.caidan.notifications.NoOpFridgeExpiryReminderSource
import com.jiating.caidan.notifications.FridgeExpiryReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class AppContainer(context: android.content.Context) {
    val database: MealDatabase = MealDatabase.create(context)
    val repository: MealRepository = MealRepository(database, context.applicationContext)
    val weekSelection: WeekSelection = WeekSelection()
}

class MealApplication : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // 清单若禁用了默认 Initializer（或 Robolectric 环境），确保 WorkManager 可用。
        runCatching { WorkManager.getInstance(this) }.onFailure {
            WorkManager.initialize(this, workManagerConfiguration)
        }
        try {
            runBlocking(Dispatchers.IO) {
                container.repository.seedIfNeeded()
                val settings = container.repository.currentSettings()
                MealReminderScheduler.syncAll(this@MealApplication, settings)
                FridgeExpiryReminderScheduler.scheduleWhenReady(NoOpFridgeExpiryReminderSource())
            }
        } catch (error: Throwable) {
            Log.e("MealApplication", "预置数据或本地推送调度失败", error)
        }
    }
}
