package com.jiating.caidan.domain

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
