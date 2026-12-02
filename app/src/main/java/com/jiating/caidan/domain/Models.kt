package com.jiating.caidan.domain

import java.time.LocalDate

enum class MealType(val label: String, val sort: Int) {
    BREAKFAST("早餐", 0),
    LUNCH("午餐", 1),
    DINNER("晚餐", 2),
    SNACK("加餐", 3),
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class Ingredient(
    val id: Long = 0,
    val name: String,
    val amount: Double?,
    val unit: String,
)

/**
 * 菜谱登记状态（家里人对这道菜的掌握程度）。
 * 先落地「会做 / 不会做」；「已尝试」预留，后续可打开。
 * 推送在冰箱匹配后会优先推荐「会做」。
 */
object DishStatus {
    const val CAN_COOK = "会做"
    const val CANNOT_COOK = "不会做"
    const val TRIED = "已尝试"

    /** 旧值「想学」兼容为「不会做」。 */
    @Deprecated("使用 CANNOT_COOK", ReplaceWith("CANNOT_COOK"))
    const val WANT_TO_LEARN = CANNOT_COOK

    val editable = listOf(CAN_COOK, CANNOT_COOK)

    fun normalize(raw: String): String {
        val value = raw.trim()
        return when (value) {
            CAN_COOK -> CAN_COOK
            CANNOT_COOK, "想学" -> CANNOT_COOK
            TRIED -> TRIED
            else -> if (value.isBlank()) CAN_COOK else CANNOT_COOK
        }
    }

    fun toggle(current: String): String =
        if (normalize(current) == CAN_COOK) CANNOT_COOK else CAN_COOK
}

data class Dish(
    val id: Long,
    val name: String,
    val category: String,
    val steps: String,
    val timeMinutes: Int,
    val tags: List<String>,
    val servings: Int,
    val note: String,
    val ingredients: List<Ingredient>,
    val status: String = DishStatus.CAN_COOK,
    /** HowToCook 等来源的成品图外链（可空）。 */
    val imageUrl: String = "",
    /** HowToCook 附加内容中的视频外链（可空，多为 B 站）。 */
    val videoUrl: String = "",
) {
    fun normalizedStatus(): String = DishStatus.normalize(status)

    fun isCanCook(): Boolean = normalizedStatus() == DishStatus.CAN_COOK
}

/** 冰箱库存条目（本地推送按此匹配菜谱食材）。 */
data class FridgeItem(
    val id: Long = 0,
    val name: String,
    val amount: Double? = null,
    val unit: String = "适量",
    val expiresOnEpochDay: Long? = null,
)

data class MealEntry(
    val id: Long,
    val weekStart: LocalDate,
    val dayOfWeek: Int,
    val mealType: MealType,
    val dishId: Long,
    val servings: Int,
)

data class Member(
    val id: Long,
    val name: String,
    val tastes: String,
    val restrictions: List<String>,
    val note: String,
)


data class AppSettings(
    val familyName: String,
    val defaultServings: Int,
    val theme: ThemeMode,
    val mealRemindersEnabled: Boolean = true,
    val breakfastReminderEnabled: Boolean = true,
    val lunchReminderEnabled: Boolean = true,
    val dinnerReminderEnabled: Boolean = true,
) {
    fun reminderEnabled(slotName: String): Boolean {
        if (!mealRemindersEnabled) return false
        return when (slotName) {
            "BREAKFAST" -> breakfastReminderEnabled
            "LUNCH" -> lunchReminderEnabled
            "DINNER" -> dinnerReminderEnabled
            else -> false
        }
    }

    companion object {
        val Default = AppSettings(
            familyName = "我的家",
            defaultServings = 3,
            theme = ThemeMode.SYSTEM,
            mealRemindersEnabled = true,
            breakfastReminderEnabled = true,
            lunchReminderEnabled = true,
            dinnerReminderEnabled = true,
        )
    }
}

object DishTaxonomy {
    val categories = listOf("家常", "荤菜", "素菜", "汤羹", "冷菜", "主食", "甜品")
    val units = listOf(
        "克", "千克", "毫升", "升",
        "个", "根", "片", "瓣", "勺", "颗", "只", "把", "条", "块", "朵", "棵",
        "适量",
    )

    fun categoryRank(category: String): Int {
        val index = categories.indexOf(category)
        return if (index < 0) categories.size else index
    }
}
