package com.jiating.caidan.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jiating.caidan.MealApplication
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.WeekCalendar
import java.time.LocalDate

class MealReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val slotName = inputData.getString(KEY_SLOT) ?: return Result.failure()
        val slot = ReminderSlot.fromMealName(slotName) ?: return Result.failure()
        val app = applicationContext as? MealApplication
            ?: return Result.retry()
        val repository = app.container.repository
        val settings = repository.currentSettings()
        if (!settings.reminderEnabled(slot.name)) {
            MealReminderScheduler.scheduleNext(applicationContext, slot, settings)
            return Result.success()
        }

        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val library = repository.listDishesOnce()
        val fridgeNames = repository.listFridge().map { it.name }.toSet()

        val yesterdayWeek = WeekCalendar.mondayOf(yesterday)
        val yesterdayIds = repository.entriesForWeek(yesterdayWeek)
            .filter { it.dayOfWeek == yesterday.dayOfWeek.value && it.mealType == slot.mealType }
            .map { it.dishId }
            .toSet()

        val recentIds = recentDishIds(repository, today, slot.mealType, days = 3)

        val canCookDishIds = repository.dishIdsAnyoneCanCook()
        val chosen = MealReminderPicker.chooseForSlot(
            libraryDishes = library,
            fridgeNames = fridgeNames,
            yesterdayDishIds = yesterdayIds,
            recentDishIds = recentIds,
            canCookDishIds = canCookDishIds,
            limit = 3,
        )
        MealNotifications.showMealReminder(applicationContext, slot, chosen, canCookDishIds)
        MealReminderScheduler.scheduleNext(applicationContext, slot, settings)
        return Result.success()
    }

    private suspend fun recentDishIds(
        repository: com.jiating.caidan.data.MealRepository,
        today: LocalDate,
        mealType: MealType,
        days: Long,
    ): Set<Long> {
        val ids = mutableSetOf<Long>()
        for (offset in 1..days) {
            val day = today.minusDays(offset)
            val week = WeekCalendar.mondayOf(day)
            repository.entriesForWeek(week)
                .filter { it.dayOfWeek == day.dayOfWeek.value && it.mealType == mealType }
                .forEach { ids += it.dishId }
        }
        return ids
    }

    companion object {
        const val KEY_SLOT = "slot"

        fun input(slot: ReminderSlot) = workDataOf(KEY_SLOT to slot.name)
    }
}
