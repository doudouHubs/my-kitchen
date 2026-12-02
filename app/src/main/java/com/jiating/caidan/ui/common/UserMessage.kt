package com.jiating.caidan.ui.common

import android.content.Context
import com.jiating.caidan.R

sealed interface UserMessage {
    data class Copied(val count: Int) : UserMessage
    data object LastWeekEmpty : UserMessage
    data object WeekCleared : UserMessage
    data object WeekAlreadyEmpty : UserMessage
    data object SaveFailed : UserMessage
}

fun UserMessage.text(context: Context): String = when (this) {
    is UserMessage.Copied -> context.getString(R.string.msg_copied, count)
    UserMessage.LastWeekEmpty -> context.getString(R.string.msg_last_week_empty)
    UserMessage.WeekCleared -> context.getString(R.string.msg_week_cleared)
    UserMessage.WeekAlreadyEmpty -> context.getString(R.string.msg_week_already_empty)
    UserMessage.SaveFailed -> context.getString(R.string.msg_save_failed)
}
