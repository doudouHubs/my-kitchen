package com.jiating.caidan.domain

import com.jiating.caidan.notifications.MealNotifications
import com.jiating.caidan.notifications.MealReminderPicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FridgeDishMatcherTest {
    @Test
    fun fullMatchWhenMainIngredientsInFridge() {
        val dish = dish(
            id = 1,
            name = "番茄炒蛋",
            "鸡蛋", "番茄", "盐", "食用油",
        )
        val match = FridgeDishMatcher.score(dish, setOf("鸡蛋", "番茄", "小葱"))
        assertTrue(match.hasAllMain)
        assertEquals(1.0, match.score, 0.01)
    }

    @Test
    fun preferCanCookMarkInNotificationLabel() {
        val can = dish(1, "蒜蓉西兰花", "西兰花", "蒜")
        val notYet = dish(2, "糖醋排骨", "排骨", "香醋")
        val canCook = setOf(1L)
        assertEquals("蒜蓉西兰花（会做）", MealNotifications.formatDishLabel(can, canCook))
        assertEquals("糖醋排骨", MealNotifications.formatDishLabel(notYet, canCook))
    }

    @Test
    fun pickerUsesFridgeMatchAndSkipsYesterday() {
        val tomatoEgg = dish(1, "番茄炒蛋", "鸡蛋", "番茄")
        val cucumber = dish(2, "凉拌黄瓜", "黄瓜", "蒜")
        val rice = dish(3, "米饭", "大米")
        val fridge = setOf("鸡蛋", "番茄", "黄瓜", "蒜", "大米")
        val chosen = MealReminderPicker.chooseForSlot(
            libraryDishes = listOf(tomatoEgg, cucumber, rice),
            fridgeNames = fridge,
            yesterdayDishIds = setOf(1L),
            recentDishIds = emptySet(),
            canCookDishIds = setOf(1L, 3L),
            limit = 2,
        )
        assertFalse(chosen.any { it.id == 1L })
        assertTrue(chosen.isNotEmpty())
        assertTrue(chosen.all { it.id in setOf(2L, 3L) })
    }

    @Test
    fun pickerPrefersAnyoneCanCookWhenFridgeMatchEqual() {
        val notYet = dish(1, "凉拌黄瓜", "黄瓜", "蒜")
        val canCook = dish(2, "蒜蓉黄瓜", "黄瓜", "蒜")
        val fridge = setOf("黄瓜", "蒜")
        val chosen = MealReminderPicker.chooseForSlot(
            libraryDishes = listOf(notYet, canCook),
            fridgeNames = fridge,
            yesterdayDishIds = emptySet(),
            recentDishIds = emptySet(),
            canCookDishIds = setOf(2L),
            limit = 1,
        )
        assertEquals(listOf(2L), chosen.map { it.id })
    }

    @Test
    fun masteryNormalizeLegacyAliases() {
        assertEquals(DishMastery.MASTERED, DishMastery.normalize("会做"))
        assertEquals(DishMastery.MASTERED, DishMastery.normalize("已掌握"))
        assertEquals(DishMastery.NOT_MASTERED, DishMastery.normalize("想学"))
        assertEquals(DishMastery.NOT_MASTERED, DishMastery.normalize("不会做"))
    }

    private fun dish(
        id: Long,
        name: String,
        vararg ingredients: String,
    ) = Dish(
        id = id,
        name = name,
        category = "家常",
        steps = "",
        timeMinutes = 10,
        tags = emptyList(),
        servings = 2,
        note = "",
        ingredients = ingredients.map { Ingredient(0, it, 1.0, "个") },
    )
}
