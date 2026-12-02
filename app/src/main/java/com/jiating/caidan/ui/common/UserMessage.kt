package com.jiating.caidan.ui.common

import android.content.Context
import com.jiating.caidan.R

sealed interface UserMessage {
    data class Copied(val count: Int) : UserMessage
    data object LastWeekEmpty : UserMessage
    data object WeekCleared : UserMessage
    data object WeekAlreadyEmpty : UserMessage
    data object SaveFailed : UserMessage
    data class ShoppingReady(val count: Int) : UserMessage
    data object WeekHasNoMeals : UserMessage
    data object ManualAdded : UserMessage
    data object CheckedCleared : UserMessage
}

fun UserMessage.text(context: Context): String = when (this) {
    is UserMessage.Copied -> context.getString(R.string.msg_copied, count)
    UserMessage.LastWeekEmpty -> context.getString(R.string.msg_last_week_empty)
    UserMessage.WeekCleared -> context.getString(R.string.msg_week_cleared)
    UserMessage.WeekAlreadyEmpty -> context.getString(R.string.msg_week_already_empty)
    UserMessage.SaveFailed -> context.getString(R.string.msg_save_failed)
    is UserMessage.ShoppingReady -> context.getString(R.string.msg_shopping_ready, count)
    UserMessage.WeekHasNoMeals -> context.getString(R.string.msg_week_has_no_meals)
    UserMessage.ManualAdded -> context.getString(R.string.msg_manual_added)
    UserMessage.CheckedCleared -> context.getString(R.string.msg_checked_cleared)
}
