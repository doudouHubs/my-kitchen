package com.jiating.caidan.domain

/**
 * 按冰箱库存匹配菜谱：主要食材优先，调味可视为常备。
 * 返回匹配分 0..1，以及是否达到「主要食材齐」门槛。
 */
data class DishFridgeMatch(
    val dish: Dish,
    val score: Double,
    val matchedMain: Int,
    val totalMain: Int,
    val missingMain: List<String>,
) {
    val hasAllMain: Boolean get() = totalMain == 0 || matchedMain == totalMain
    val hasMostMain: Boolean get() = totalMain == 0 || matchedMain.toDouble() / totalMain >= 0.67
}

object FridgeDishMatcher {
    private val alwaysOnHand = setOf(
        "盐", "白糖", "糖", "冰糖", "生抽", "老抽", "香醋", "醋", "料酒",
        "食用油", "香油", "淀粉", "花椒", "花椒粉", "胡椒粉", "鸡精", "味精",
    )

    fun normalize(name: String): String =
        name.trim()
            .replace(" ", "")
            .removeSuffix("适量")
            .lowercase()

    fun isSeasoning(name: String): Boolean {
        val n = normalize(name)
        if (n in alwaysOnHand.map { normalize(it) }) return true
        return IngredientCategories.of(name) == IngredientCategories.SEASONING
    }

    fun score(dish: Dish, fridgeNames: Set<String>): DishFridgeMatch {
        val stock = fridgeNames.map { normalize(it) }.toSet()
        val mains = dish.ingredients
            .map { it.name.trim() }
            .filter { it.isNotEmpty() && !isSeasoning(it) }
            .distinct()
        if (mains.isEmpty()) {
            return DishFridgeMatch(dish, 1.0, 0, 0, emptyList())
        }
        val missing = mains.filter { main ->
            val key = normalize(main)
            stock.none { stockName -> stockName.contains(key) || key.contains(stockName) }
        }
        val matched = mains.size - missing.size
        val score = matched.toDouble() / mains.size
        return DishFridgeMatch(dish, score, matched, mains.size, missing)
    }

    fun rank(
        dishes: List<Dish>,
        fridgeNames: Set<String>,
        minScore: Double = 0.67,
    ): List<DishFridgeMatch> =
        dishes.map { score(it, fridgeNames) }
            .filter { it.score >= minScore }
            .sortedWith(
                compareByDescending<DishFridgeMatch> { it.score }
                    .thenByDescending { it.matchedMain }
                    .thenByDescending { it.dish.isCanCook() }
                    .thenBy { it.dish.name },
            )
}
