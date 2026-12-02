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

data class ShoppingItem(
    val id: Long,
    val weekStart: LocalDate,
    val name: String,
    val amount: Double?,
    val unit: String,
    val category: String,
    val checked: Boolean,
    val manual: Boolean,
    val sourceDishes: List<String>,
    val alsoToTaste: Boolean = false,
)

data class AppSettings(
    val familyName: String,
    val defaultServings: Int,
    val theme: ThemeMode,
) {
    companion object {
        val Default = AppSettings(
            familyName = "我的家",
            defaultServings = 3,
            theme = ThemeMode.SYSTEM,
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
