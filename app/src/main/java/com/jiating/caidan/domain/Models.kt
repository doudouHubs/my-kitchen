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
 * 家人会做菜谱：只存在 [MemberCanCook] 关联（有记录=会做）。
 * dishes.status 仅作旧数据迁移来源，业务以关联表为准。
 */
data class MemberCanCook(
    val memberId: Long,
    val dishId: Long,
)

/** @deprecated 旧全局文案；迁移兼容用。 */
object DishMastery {
    const val MASTERED = "已掌握"
    const val NOT_MASTERED = "未掌握"

    fun normalize(raw: String): String {
        val value = raw.trim()
        return when (value) {
            MASTERED, "会做" -> MASTERED
            else -> NOT_MASTERED
        }
    }

    fun isMastered(status: String): Boolean = normalize(status) == MASTERED
}

object DishStatus {
    const val CAN_COOK = "会做"
    const val CANNOT_COOK = "不会做"
    const val WANT_TO_LEARN = "不会做"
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
    /** 遗留字段，掌握关系请看 [MemberCanCook]。 */
    val status: String = "",
    /** HowToCook 等来源的成品图外链（可空）。 */
    val imageUrl: String = "",
    /** HowToCook 附加内容中的视频外链（可空，多为 B 站）。 */
    val videoUrl: String = "",
)

/** 冰箱库存条目（种子与自定义同一实体，本地 Room 存储）。 */
data class FridgeItem(
    val id: Long = 0,
    val name: String,
    val amount: Double? = null,
    val unit: String = "适量",
    val expiresOnEpochDay: Long? = null,
    /** 蔬果/肉禽/…/其他；空则按名称自动归类。 */
    val category: String = "",
) {
    fun resolvedCategory(): String =
        category.ifBlank { IngredientCategories.of(name) }.ifBlank { IngredientCategories.OTHER }

    fun nameKey(): String = normalizeFridgeNameKey(name)
}

fun normalizeFridgeNameKey(name: String): String = name.trim().lowercase()

sealed interface SaveFridgeResult {
    data class Saved(val id: Long) : SaveFridgeResult
    data object DuplicateName : SaveFridgeResult
    data object BlankName : SaveFridgeResult
}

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
    /** 选中的预制卡通头像标识，见 [MemberAvatarCatalog]。 */
    val avatarKey: String = MemberAvatarCatalog.DEFAULT_KEY,
)


data class AppSettings(
    val familyName: String,
    val defaultServings: Int,
    val theme: ThemeMode,
    val mealRemindersEnabled: Boolean = true,
    val breakfastReminderEnabled: Boolean = true,
    val lunchReminderEnabled: Boolean = true,
    val dinnerReminderEnabled: Boolean = true,
    val liquidGlassDynamics: Boolean = true,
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
            liquidGlassDynamics = true,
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
