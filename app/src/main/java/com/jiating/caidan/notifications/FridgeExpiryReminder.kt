package com.jiating.caidan.notifications

import java.time.LocalDate

/**
 * 冰箱保质期提醒预留接口。
 * 冰箱模块落地并带有 [expiresOn] 字段后，由调度器每日检查并弹出通知。
 */
data class FridgeItemExpiry(
    val id: Long,
    val name: String,
    val expiresOn: LocalDate,
)

interface FridgeExpiryReminderSource {
    suspend fun itemsExpiringWithin(days: Int): List<FridgeItemExpiry>
}

/** 冰箱模块尚未落地时的空实现。 */
class NoOpFridgeExpiryReminderSource : FridgeExpiryReminderSource {
    override suspend fun itemsExpiringWithin(days: Int): List<FridgeItemExpiry> = emptyList()
}

object FridgeExpiryReminderScheduler {
    const val WORK_NAME = "fridge_expiry_reminder"

    fun scheduleWhenReady(
        @Suppress("UNUSED_PARAMETER") source: FridgeExpiryReminderSource,
    ) {
        // 预留：接入冰箱数据后，用 WorkManager 每天检查临期食材。
    }
}
