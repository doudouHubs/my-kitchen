package com.jiating.caidan.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.jiating.caidan.MainActivity
import com.jiating.caidan.R
import com.jiating.caidan.domain.Dish

object MealNotifications {
    const val CHANNEL_MEALS = "meal_reminders"
    const val CHANNEL_FRIDGE = "fridge_expiry"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MEALS,
                context.getString(R.string.notify_channel_meals),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notify_channel_meals_desc)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FRIDGE,
                context.getString(R.string.notify_channel_fridge),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notify_channel_fridge_desc)
            },
        )
    }

    fun formatDishLabel(dish: Dish, canCookDishIds: Set<Long>): String =
        if (dish.id in canCookDishIds) {
            "${dish.name}（会做）"
        } else {
            dish.name
        }

    fun showMealReminder(
        context: Context,
        slot: ReminderSlot,
        dishes: List<Dish>,
        canCookDishIds: Set<Long> = emptySet(),
    ) {
        ensureChannels(context)
        val hasCanCook = dishes.any { it.id in canCookDishIds }
        val title = when (slot) {
            ReminderSlot.BREAKFAST -> context.getString(R.string.notify_breakfast_title)
            ReminderSlot.LUNCH -> context.getString(R.string.notify_lunch_title)
            ReminderSlot.DINNER -> context.getString(R.string.notify_dinner_title)
        }.let { base ->
            if (hasCanCook) context.getString(R.string.notify_title_with_can_cook, base) else base
        }
        val body = if (dishes.isEmpty()) {
            context.getString(R.string.notify_meal_empty, slot.mealType.label)
        } else {
            context.getString(
                R.string.notify_meal_body,
                dishes.joinToString("、") { formatDishLabel(it, canCookDishIds) },
            )
        }
        val launch = PendingIntent.getActivity(
            context,
            slot.ordinal,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_MEALS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(launch)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(100 + slot.ordinal, notification)
    }
}
