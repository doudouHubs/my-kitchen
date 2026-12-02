package com.jiating.caidan.data.howtocook

/**
 * 下饭菜优先：按菜名与正文关键词打分，分数高的排前面导入。
 */
object RiceMealRanker {
    /** 经典配米饭家常菜，命中菜名时加权。 */
    private val classicNames = listOf(
        "红烧肉", "鱼香茄子", "西红柿炒鸡蛋", "番茄炒蛋", "回锅肉", "鱼香肉丝",
        "宫保鸡丁", "麻婆豆腐", "红烧茄子", "糖醋排骨", "糖醋里脊", "可乐鸡翅",
        "地三鲜", "水煮肉片", "蒜苔炒肉", "小炒肉", "香干肉丝", "干煸",
        "梅菜扣肉", "辣子鸡", "尖椒炒牛肉", "土豆炖排骨",
    )

    private val nameKeywords = listOf(
        "下饭", "红烧", "鱼香", "回锅", "宫保", "麻婆", "炒蛋", "肉丝", "肉片",
        "烧茄子", "干煸", "蒜苔", "糖醋", "小炒", "地三鲜", "辣子鸡", "梅菜", "扣肉",
    )

    private val textKeywords = listOf(
        "下饭", "配米饭", "拌饭", "盖饭", "米饭", "白饭", "蒸饭", "过瘾", "开胃",
    )

    fun score(name: String, note: String = "", steps: String = "", category: String = ""): Int {
        val blob = "$name\n$note\n$steps"
        var score = 0
        for (classic in classicNames) {
            if (name.contains(classic)) score += 25
        }
        for (keyword in nameKeywords) {
            if (name.contains(keyword)) score += 10
        }
        for (keyword in textKeywords) {
            if (blob.contains(keyword)) score += 4
        }
        when (category) {
            "荤菜", "素菜", "家常" -> score += 5
            "汤羹" -> score -= 5
            "甜品" -> score -= 20
        }
        return score
    }

    fun <T> sortByRicePreference(
        items: List<T>,
        name: (T) -> String,
        note: (T) -> String = { "" },
        steps: (T) -> String = { "" },
        category: (T) -> String = { "" },
    ): List<T> {
        return items.sortedWith(
            compareByDescending<T> { score(name(it), note(it), steps(it), category(it)) }
                .thenBy { name(it) },
        )
    }
}
