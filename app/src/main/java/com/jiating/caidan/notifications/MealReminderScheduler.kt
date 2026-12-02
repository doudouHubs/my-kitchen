package com.jiating.caidan.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.jiating.caidan.domain.AppSettings
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object MealReminderScheduler {
    fun syncAll(context: Context, settings: AppSettings) {
        MealNotifications.ensureChannels(context)
        ReminderSlot.entries.forEach { slot ->
            if (settings.reminderEnabled(slot.name)) {
                scheduleNext(context, slot, settings)
            } else {
                cancel(context, slot)
            }
        }
    }

    fun scheduleNext(context: Context, slot: ReminderSlot, settings: AppSettings) {
        if (!settings.reminderEnabled(slot.name)) {
            cancel(context, slot)
            return
        }
        val delay = millisUntilNext(slot.hour, slot.minute)
        val request = OneTimeWorkRequestBuilder<MealReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(MealReminderWorker.input(slot))
            .addTag(slot.workName)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            slot.workName,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel(context: Context, slot: ReminderSlot) {
        WorkManager.getInstance(context).cancelUniqueWork(slot.workName)
    }

    fun cancelAll(context: Context) {
        ReminderSlot.entries.forEach { cancel(context, it) }
    }

    fun millisUntilNext(hour: Int, minute: Int, now: LocalDateTime = LocalDateTime.now()): Long {
        var next = now.toLocalDate().atTime(hour, minute)
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next).toMillis().coerceAtLeast(1_000L)
    }
}
