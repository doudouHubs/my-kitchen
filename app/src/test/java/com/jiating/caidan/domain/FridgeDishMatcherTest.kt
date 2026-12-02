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
            status = DishStatus.CAN_COOK,
            "鸡蛋", "番茄", "盐", "食用油",
        )
        val match = FridgeDishMatcher.score(dish, setOf("鸡蛋", "番茄", "小葱"))
        assertTrue(match.hasAllMain)
        assertEquals(1.0, match.score, 0.01)
    }

    @Test
    fun preferCanCookMarkInNotificationLabelOnly() {
        val can = dish(1, "蒜蓉西兰花", DishStatus.CAN_COOK, "西兰花", "蒜")
        val cannot = dish(2, "糖醋排骨", DishStatus.CANNOT_COOK, "排骨", "香醋")
        assertEquals("蒜蓉西兰花（会做）", MealNotifications.formatDishLabel(can))
        assertEquals("糖醋排骨", MealNotifications.formatDishLabel(cannot))
    }

    @Test
    fun pickerUsesFridgeMatchAndSkipsYesterday() {
        val tomatoEgg = dish(1, "番茄炒蛋", DishStatus.CAN_COOK, "鸡蛋", "番茄")
        val cucumber = dish(2, "凉拌黄瓜", DishStatus.CANNOT_COOK, "黄瓜", "蒜")
        val rice = dish(3, "米饭", DishStatus.CAN_COOK, "大米")
        val fridge = setOf("鸡蛋", "番茄", "黄瓜", "蒜", "大米")
        val chosen = MealReminderPicker.chooseForSlot(
            libraryDishes = listOf(tomatoEgg, cucumber, rice),
            fridgeNames = fridge,
            yesterdayDishIds = setOf(1L),
            recentDishIds = emptySet(),
            limit = 2,
        )
        assertFalse(chosen.any { it.id == 1L })
        assertTrue(chosen.isNotEmpty())
        assertTrue(chosen.all { it.id in setOf(2L, 3L) })
    }

    @Test
    fun pickerPrefersCanCookWhenFridgeMatchEqual() {
        val cannot = dish(1, "凉拌黄瓜", DishStatus.CANNOT_COOK, "黄瓜", "蒜")
        val can = dish(2, "蒜蓉黄瓜", DishStatus.CAN_COOK, "黄瓜", "蒜")
        val fridge = setOf("黄瓜", "蒜")
        val chosen = MealReminderPicker.chooseForSlot(
            libraryDishes = listOf(cannot, can),
            fridgeNames = fridge,
            yesterdayDishIds = emptySet(),
            recentDishIds = emptySet(),
            limit = 1,
        )
        assertEquals(listOf(2L), chosen.map { it.id })
    }

    @Test
    fun statusToggleSwitchesBetweenCanAndCannot() {
        assertEquals(DishStatus.CANNOT_COOK, DishStatus.toggle(DishStatus.CAN_COOK))
        assertEquals(DishStatus.CAN_COOK, DishStatus.toggle(DishStatus.CANNOT_COOK))
        assertEquals(DishStatus.CANNOT_COOK, DishStatus.normalize("想学"))
    }

    private fun dish(
        id: Long,
        name: String,
        status: String,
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
        status = status,
    )
}
