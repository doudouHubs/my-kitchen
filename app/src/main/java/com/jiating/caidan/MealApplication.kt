package com.jiating.caidan

import android.app.Application
import android.util.Log
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.data.local.MealDatabase
import com.jiating.caidan.domain.WeekSelection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class AppContainer(context: android.content.Context) {
    val database: MealDatabase = MealDatabase.create(context)
    val repository: MealRepository = MealRepository(database)
    val weekSelection: WeekSelection = WeekSelection()
}

class MealApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        try {
            runBlocking(Dispatchers.IO) {
                container.repository.seedIfNeeded()
            }
        } catch (error: Throwable) {
            Log.e("MealApplication", "预置数据没有写入", error)
        }
    }
}
