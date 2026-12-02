package com.jiating.caidan.notifications

import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.FridgeDishMatcher
import com.jiating.caidan.domain.MealType

enum class ReminderSlot(
    val mealType: MealType,
    val hour: Int,
    val minute: Int,
    val workName: String,
) {
    BREAKFAST(MealType.BREAKFAST, 7, 30, "meal_reminder_breakfast"),
    LUNCH(MealType.LUNCH, 11, 45, "meal_reminder_lunch"),
    DINNER(MealType.DINNER, 17, 45, "meal_reminder_dinner"),
    ;

    companion object {
        fun fromWorkName(name: String): ReminderSlot? = entries.firstOrNull { it.workName == name }

        fun fromMealName(name: String): ReminderSlot? =
            entries.firstOrNull { it.mealType.name == name || it.name == name }
    }
}

/**
 * 推送选菜：
 * 1) 只从菜谱库挑，且冰箱主要食材匹配（优先全齐，再放宽到约 2/3）；
 * 2) 同匹配分下优先「任意家人会做」的菜；
 * 3) 排除昨天同餐次已安排的菜；
 * 4) 再优先排除近期安排过的；
 * 5) 绝不推荐菜谱库以外的菜。
 */
object MealReminderPicker {
    fun chooseForSlot(
        libraryDishes: List<Dish>,
        fridgeNames: Set<String>,
        yesterdayDishIds: Set<Long>,
        recentDishIds: Set<Long>,
        canCookDishIds: Set<Long> = emptySet(),
        limit: Int = 3,
    ): List<Dish> {
        if (libraryDishes.isEmpty()) return emptyList()

        val fullMatch = FridgeDishMatcher.rank(libraryDishes, fridgeNames, minScore = 0.999)
        val mainMatch = FridgeDishMatcher.rank(libraryDishes, fridgeNames, minScore = 0.67)

        fun prioritizeCanCook(pool: List<Dish>): List<Dish> =
            pool.sortedByDescending { it.id in canCookDishIds }

        fun select(pool: List<Dish>): List<Dish> {
            val ranked = prioritizeCanCook(pool)
            val strict = ranked.filter { it.id !in yesterdayDishIds && it.id !in recentDishIds }
            if (strict.isNotEmpty()) return strict.take(limit)
            val noYesterday = ranked.filter { it.id !in yesterdayDishIds }
            if (noYesterday.isNotEmpty()) return noYesterday.take(limit)
            return emptyList()
        }

        select(fullMatch.map { it.dish }).takeIf { it.isNotEmpty() }?.let { return it }
        select(mainMatch.map { it.dish }).takeIf { it.isNotEmpty() }?.let { return it }

        // 匹配结果都撞上昨天时：仍只在已匹配菜里退回（不引入冰箱做不了的菜）
        if (fullMatch.isNotEmpty()) return prioritizeCanCook(fullMatch.map { it.dish }).take(limit)
        if (mainMatch.isNotEmpty()) return prioritizeCanCook(mainMatch.map { it.dish }).take(limit)
        return emptyList()
    }
}
