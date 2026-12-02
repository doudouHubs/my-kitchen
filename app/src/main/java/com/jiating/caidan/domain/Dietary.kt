package com.jiating.caidan.domain

data class DietFlag(
    val id: String,
    val reason: String,
    val conflictKeywords: List<String> = emptyList(),
    val suggestKeywords: List<String> = conflictKeywords,
    val tagOnly: Boolean = false,
)

data class Conflict(
    val memberId: Long,
    val memberName: String,
    val flag: String,
    val reason: String,
)

data class PlanConflict(
    val dayOfWeek: Int,
    val meal: MealType,
    val dishName: String,
    val details: List<Conflict>,
)

object DietaryCatalog {
    val styleTags = listOf("清淡", "快手")

    val flags = listOf(
        DietFlag(
            id = "辣",
            reason = "不能吃辣",
            suggestKeywords = listOf("干辣椒", "辣椒", "花椒", "豆瓣", "泡椒", "小米辣", "剁椒"),
            tagOnly = true,
        ),
        DietFlag(
            id = "海鲜",
            reason = "不能吃海鲜",
            conflictKeywords = listOf("虾", "蟹", "蛤", "生蚝", "鱿鱼", "海参", "鱼肉", "带鱼", "鲈鱼", "鲫鱼", "三文鱼", "扇贝", "鲍鱼"),
        ),
        DietFlag(
            id = "坚果",
            reason = "不能吃坚果",
            conflictKeywords = listOf("花生", "核桃", "杏仁", "腰果", "松子", "榛子", "开心果"),
        ),
        DietFlag(
            id = "鸡蛋",
            reason = "不能吃鸡蛋",
            conflictKeywords = listOf("鸡蛋", "皮蛋", "蛋液", "蛋清", "蛋黄", "咸蛋"),
        ),
        DietFlag(
            id = "乳制品",
            reason = "不能吃乳制品",
            conflictKeywords = listOf("牛奶", "酸奶", "黄油", "奶酪", "奶油", "奶粉", "炼乳"),
        ),
        DietFlag(
            id = "猪肉",
            reason = "不吃猪肉",
            conflictKeywords = listOf("猪肉", "五花", "排骨", "瘦肉", "里脊", "猪蹄", "培根", "火腿", "肉丝"),
        ),
        DietFlag(
            id = "牛肉",
            reason = "不吃牛肉",
            conflictKeywords = listOf("牛肉", "牛腩", "牛腱"),
        ),
        DietFlag(
            id = "羊肉",
            reason = "不吃羊肉",
            conflictKeywords = listOf("羊肉", "羊排"),
        ),
        DietFlag(
            id = "香菜",
            reason = "不吃香菜",
            conflictKeywords = listOf("香菜"),
        ),
        DietFlag(
            id = "葱",
            reason = "不吃葱",
            conflictKeywords = listOf("小葱", "大葱", "香葱", "葱花", "葱段", "葱油", "青葱"),
        ),
        DietFlag(
            id = "麸质",
            reason = "避免麸质",
            conflictKeywords = listOf("面粉", "面条", "馒头", "面包", "饺子", "麦片", "意面"),
        ),
        DietFlag(
            id = "素食",
            reason = "吃素",
        ),
    )

    fun dishTags(): List<String> = styleTags + flags.map { it.id }

    fun restrictionOptions(): List<String> = flags.map { it.id }

    fun suggestions(ingredientNames: List<String>, existing: Set<String>): List<String> {
        return flags.mapNotNull { flag ->
            if (flag.id in existing || flag.id == "素食") return@mapNotNull null
            val names = ingredientNames.map { it.trim() }.filter { it.isNotEmpty() }
            val hit = if (flag.id == "葱") {
                names.any { matchesScallion(it) }
            } else {
                flag.suggestKeywords.any { keyword -> names.any { it.contains(keyword) } }
            }
            if (hit) flag.id else null
        }
    }
}

private val meatKeywords = listOf(
    "鸡肉", "鸡胸", "鸡腿", "鸡翅", "鸡丁", "鸡块",
    "牛肉", "牛腩", "牛腱",
    "羊肉", "羊排",
    "猪肉", "五花", "排骨", "瘦肉", "里脊", "猪蹄", "培根", "火腿",
    "肉丝", "肉末", "肉片", "肉丁",
    "虾", "蟹", "鱼肉", "带鱼", "鲈鱼", "鲫鱼",
)

private val meatTags = setOf("猪肉", "牛肉", "羊肉", "海鲜")

fun conflictsFor(dish: Dish, members: List<Member>): List<Conflict> {
    if (members.isEmpty()) return emptyList()
    return members.flatMap { member ->
        member.restrictions.mapNotNull { flagId ->
            val flag = DietaryCatalog.flags.firstOrNull { it.id == flagId } ?: return@mapNotNull null
            if (!dishHits(dish, flag)) return@mapNotNull null
            Conflict(
                memberId = member.id,
                memberName = member.name,
                flag = flag.id,
                reason = flag.reason,
            )
        }
    }.distinctBy { it.memberId to it.flag }
}

fun summarizeConflicts(conflicts: List<Conflict>): String =
    conflicts.groupBy { it.memberName }
        .entries
        .joinToString("；") { (name, items) ->
            name + "：" + items.joinToString("、") { it.reason }
        }

fun collectPlanConflicts(
    entries: List<MealEntry>,
    dishesById: Map<Long, Dish>,
    members: List<Member>,
): List<PlanConflict> {
    return entries.mapNotNull { entry ->
        val dish = dishesById[entry.dishId] ?: return@mapNotNull null
        val details = conflictsFor(dish, members)
        if (details.isEmpty()) {
            null
        } else {
            PlanConflict(entry.dayOfWeek, entry.mealType, dish.name, details)
        }
    }.sortedWith(compareBy({ it.dayOfWeek }, { it.meal.sort }, { it.dishName }))
}

fun filterDishes(dishes: List<Dish>, query: String, category: String?): List<Dish> {
    val keyword = query.trim()
    return dishes.filter { dish ->
        val categoryMatches = category == null || dish.category == category
        val textMatches = keyword.isEmpty() ||
            dish.name.contains(keyword, ignoreCase = true) ||
            dish.tags.any { it.contains(keyword, ignoreCase = true) } ||
            dish.ingredients.any { it.name.contains(keyword, ignoreCase = true) } ||
            dish.note.contains(keyword, ignoreCase = true)
        categoryMatches && textMatches
    }.sortedWith(compareBy({ DishTaxonomy.categoryRank(it.category) }, { it.name }))
}

private fun dishHits(dish: Dish, flag: DietFlag): Boolean {
    return when (flag.id) {
        "素食" -> conflictsWithVegetarian(dish)
        else -> {
            if (flag.id in dish.tags) return true
            if (flag.tagOnly) return false
            val names = dish.ingredients.map { it.name }
            if (flag.id == "葱") {
                names.any { matchesScallion(it) }
            } else {
                flag.conflictKeywords.any { keyword -> names.any { it.contains(keyword) } }
            }
        }
    }
}

/**
 * 「素食」按不吃肉和海鲜计算。蛋和奶要单独勾选，避免把番茄炒蛋误判成荤菜。
 * 菜谱上标了「素食」就以标签为准。
 */
private fun conflictsWithVegetarian(dish: Dish): Boolean {
    if ("素食" in dish.tags) return false
    if (dish.tags.any { it in meatTags }) return true
    return dish.ingredients.any { ingredient ->
        meatKeywords.any { ingredient.name.contains(it) }
    }
}

/** 洋葱不算葱。小葱、大葱、葱花才会触发「不吃葱」。 */
internal fun matchesScallion(name: String): Boolean {
    if (name.contains("洋葱")) return false
    if (name == "葱") return true
    return name.contains("小葱") ||
        name.contains("大葱") ||
        name.contains("香葱") ||
        name.contains("葱花") ||
        name.contains("葱段") ||
        name.contains("葱油") ||
        name.contains("青葱")
}
