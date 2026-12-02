package com.jiating.caidan.domain

import kotlin.math.roundToInt

data class PlannedDish(
    val dishName: String,
    val recipeServings: Int,
    val mealServings: Int,
    val ingredients: List<Ingredient>,
)

data class ShoppingDraft(
    val name: String,
    val amount: Double?,
    val unit: String,
    val category: String,
    val sourceDishes: List<String>,
)

object IngredientCategories {
    const val PRODUCE = "蔬果"
    const val MEAT = "肉禽"
    const val SEAFOOD = "水产"
    const val EGG_DAIRY = "蛋奶"
    const val DRY = "干货"
    const val STAPLE = "主食粮油"
    const val SEASONING = "调味"
    const val OTHER = "其他"

    val order = listOf(PRODUCE, MEAT, SEAFOOD, EGG_DAIRY, DRY, STAPLE, SEASONING, OTHER)

    fun of(name: String): String {
        val item = name.trim()
        fun has(vararg keys: String) = keys.any { item.contains(it) }
        return when {
            has("盐", "糖", "酱油", "生抽", "老抽", "醋", "料酒", "淀粉", "花椒", "八角", "豆瓣", "胡椒", "蚝油", "辣椒", "泡椒") ->
                SEASONING
            has("油") && !has("油菜", "油麦") -> SEASONING
            has("虾", "蟹", "蛤", "蚝", "鱿鱼", "海参", "鱼") && !has("鱼香") -> SEAFOOD
            has("蛋", "奶", "酸奶") -> EGG_DAIRY
            has("大米", "米饭", "糯米", "小米", "面条", "面粉", "馒头", "意面") -> STAPLE
            has("肉", "鸡", "牛", "羊", "排骨", "翅") -> MEAT
            has("花生", "银耳", "莲子", "枸杞", "木耳", "紫菜") -> DRY
            has(
                "菜", "瓜", "茄", "椒", "豆", "笋", "菇", "萝卜", "土豆", "番茄", "西红柿",
                "葱", "姜", "蒜", "西兰花", "菠菜", "洋葱", "冬瓜", "玉米", "香蕉", "草莓", "苹果",
            ) -> PRODUCE
            else -> OTHER
        }
    }
}

object ShoppingListBuilder {
    private val notForShopping = setOf("水", "清水", "温水", "开水", "热水", "冷水", "饮用水")

    fun build(plans: List<PlannedDish>): List<ShoppingDraft> {
        val grouped = linkedMapOf<Pair<String, String>, Accumulator>()
        for (plan in plans) {
            val factor = plan.mealServings.coerceAtLeast(1).toDouble() / plan.recipeServings.coerceAtLeast(1)
            for (ingredient in plan.ingredients) {
                val name = ingredient.name.trim()
                if (name.isEmpty() || name in notForShopping) continue
                val numeric = ingredient.amount
                val unit = if (numeric == null || ingredient.unit.isBlank() || ingredient.unit == "适量") {
                    "适量"
                } else {
                    ingredient.unit
                }
                val scaled = if (unit == "适量" || numeric == null) null else scale(numeric, factor, unit)
                val key = name to unit
                val accumulator = grouped.getOrPut(key) { Accumulator(name, unit) }
                accumulator.add(scaled, plan.dishName)
            }
        }
        return grouped.values.map { it.toDraft() }.sortedWith(
            compareBy(
                { IngredientCategories.order.indexOf(it.category).let { index -> if (index < 0) 99 else index } },
                { it.name },
            ),
        )
    }

    private fun scale(amount: Double, factor: Double, unit: String): Double {
        val raw = amount * factor
        return if (unit in Quantities.countUnits) {
            raw.roundToInt().coerceAtLeast(1).toDouble()
        } else {
            val tenths = (raw * 10).roundToInt()
            if (tenths <= 0 && raw > 0) 0.1 else tenths / 10.0
        }
    }

    private class Accumulator(
        val name: String,
        val unit: String,
    ) {
        private var amount: Double? = null
        private var anyNumeric = false
        private val dishes = linkedSetOf<String>()

        fun add(scaled: Double?, dishName: String) {
            dishes.add(dishName)
            if (scaled != null) {
                anyNumeric = true
                amount = (amount ?: 0.0) + scaled
            }
        }

        fun toDraft(): ShoppingDraft {
            return ShoppingDraft(
                name = name,
                amount = if (unit == "适量" || !anyNumeric) null else amount,
                unit = unit,
                category = IngredientCategories.of(name),
                sourceDishes = dishes.toList(),
            )
        }
    }
}
