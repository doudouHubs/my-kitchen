package com.jiating.caidan.domain

/**
 * 把 ML Kit 英文标签映射到家常冰箱食材中文名。
 * 未命中映射时返回 null（避免把 Furniture/Person 之类写进库存）。
 */
object FridgeFoodLabels {
    data class MappedFood(
        val name: String,
        val unit: String,
        val defaultAmount: Double?,
    )

    private val map: Map<String, MappedFood> = mapOf(
        "egg" to MappedFood("鸡蛋", "个", 1.0),
        "food" to MappedFood("食材", "适量", null),
        "fruit" to MappedFood("水果", "个", 1.0),
        "apple" to MappedFood("苹果", "个", 1.0),
        "banana" to MappedFood("香蕉", "根", 1.0),
        "orange" to MappedFood("橙子", "个", 1.0),
        "lemon" to MappedFood("柠檬", "个", 1.0),
        "grape" to MappedFood("葡萄", "串", 1.0),
        "strawberry" to MappedFood("草莓", "盒", 1.0),
        "watermelon" to MappedFood("西瓜", "个", 1.0),
        "pear" to MappedFood("梨", "个", 1.0),
        "peach" to MappedFood("桃", "个", 1.0),
        "mango" to MappedFood("芒果", "个", 1.0),
        "pineapple" to MappedFood("菠萝", "个", 1.0),
        "tomato" to MappedFood("番茄", "个", 1.0),
        "vegetable" to MappedFood("蔬菜", "适量", null),
        "broccoli" to MappedFood("西兰花", "颗", 1.0),
        "carrot" to MappedFood("胡萝卜", "根", 1.0),
        "cucumber" to MappedFood("黄瓜", "根", 1.0),
        "lettuce" to MappedFood("生菜", "颗", 1.0),
        "cabbage" to MappedFood("卷心菜", "颗", 1.0),
        "onion" to MappedFood("洋葱", "个", 1.0),
        "garlic" to MappedFood("蒜", "头", 1.0),
        "potato" to MappedFood("土豆", "个", 1.0),
        "corn" to MappedFood("玉米", "根", 1.0),
        "pepper" to MappedFood("青椒", "个", 1.0),
        "bell pepper" to MappedFood("彩椒", "个", 1.0),
        "chili" to MappedFood("辣椒", "个", 1.0),
        "mushroom" to MappedFood("蘑菇", "盒", 1.0),
        "spinach" to MappedFood("菠菜", "把", 1.0),
        "eggplant" to MappedFood("茄子", "根", 1.0),
        "pumpkin" to MappedFood("南瓜", "块", 1.0),
        "radish" to MappedFood("萝卜", "根", 1.0),
        "meat" to MappedFood("肉", "克", 300.0),
        "pork" to MappedFood("猪肉", "克", 300.0),
        "beef" to MappedFood("牛肉", "克", 300.0),
        "chicken" to MappedFood("鸡肉", "克", 300.0),
        "poultry" to MappedFood("禽肉", "克", 300.0),
        "seafood" to MappedFood("海鲜", "克", 200.0),
        "fish" to MappedFood("鱼", "条", 1.0),
        "shrimp" to MappedFood("虾", "克", 200.0),
        "crab" to MappedFood("蟹", "只", 1.0),
        "dairy" to MappedFood("奶制品", "盒", 1.0),
        "milk" to MappedFood("牛奶", "毫升", 250.0),
        "cheese" to MappedFood("奶酪", "块", 1.0),
        "yogurt" to MappedFood("酸奶", "盒", 1.0),
        "butter" to MappedFood("黄油", "克", 50.0),
        "bread" to MappedFood("面包", "袋", 1.0),
        "rice" to MappedFood("大米", "克", 500.0),
        "noodle" to MappedFood("面条", "克", 200.0),
        "pasta" to MappedFood("意面", "克", 200.0),
        "tofu" to MappedFood("豆腐", "块", 1.0),
        "bean" to MappedFood("豆类", "克", 200.0),
        "sausage" to MappedFood("香肠", "根", 1.0),
        "ham" to MappedFood("火腿", "片", 5.0),
        "bottle" to MappedFood("瓶装饮品", "瓶", 1.0),
        "drink" to MappedFood("饮料", "瓶", 1.0),
        "juice" to MappedFood("果汁", "瓶", 1.0),
        "water" to MappedFood("矿泉水", "瓶", 1.0),
        "sauce" to MappedFood("酱料", "瓶", 1.0),
        "condiment" to MappedFood("调味品", "瓶", 1.0),
        "oil" to MappedFood("食用油", "毫升", 500.0),
        "egg carton" to MappedFood("鸡蛋", "个", 10.0),
    )

    /** 非食材标签，直接忽略。 */
    private val ignored = setOf(
        "person", "human", "face", "clothing", "furniture", "table", "chair",
        "room", "indoor", "outdoor", "sky", "building", "car", "phone",
        "screenshot", "text", "poster", "cartoon", "toy",
    )

    fun mapLabel(raw: String, confidence: Float, minConfidence: Float = 0.55f): MappedFood? {
        if (confidence < minConfidence) return null
        val key = raw.trim().lowercase()
        if (key.isEmpty() || key in ignored) return null
        map[key]?.let { return it }
        // 部分匹配：如 "cherry tomato" → tomato
        map.entries
            .filter { (label, _) -> key.contains(label) || label.contains(key) }
            .maxByOrNull { (label, _) -> label.length }
            ?.value
            ?.let { return it }
        return null
    }
}
