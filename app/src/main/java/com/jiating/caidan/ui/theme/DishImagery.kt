package com.jiating.caidan.ui.theme

/**
 * 菜名/分类对应的高清食物图（Unsplash）。
 * 离线时 Coil 失败会回退到分类渐变底。
 */
fun dishImageUrl(dishName: String, category: String): String {
    val id = dishPhotoId[dishName] ?: categoryPhotoId[category] ?: "1546069901-ba9599a7e63c"
    return "https://images.unsplash.com/photo-$id?auto=format&fit=crop&w=1600&q=85"
}

private val dishPhotoId = mapOf(
    "番茄炒蛋" to "1482049016688-2d3e1b311543",
    "米饭" to "1516684669134-de6f7c973a1f",
    "红烧肉" to "1432139509613-5c4255815697",
    "宫保鸡丁" to "1604908176997-125f25cc7fca",
    "麻婆豆腐" to "1546833999-b9f581a1996d",
    "蒜蓉西兰花" to "1628773822503-930a7eaecf80",
    "紫菜蛋花汤" to "1547592166-23ac45744acd",
    "番茄牛腩" to "1604908554029-dd868af3d2d6",
    "鱼香肉丝" to "1555939594-58d7cb561ad1",
    "糖醋排骨" to "1529692236671-f1f6cf9683ba",
    "凉拌黄瓜" to "1449300078653-a493a5ffb9f9",
    "蛋炒饭" to "1603133876758-faa7f95fcd5f",
    "红烧茄子" to "1512621776951-a57141f2eefd",
    "冬瓜排骨汤" to "1476718406331-e4a3d7b6b4b1",
    "青椒土豆丝" to "1512054502232-10a5290f7df4",
    "蒸蛋羹" to "1498831512386-630662bf24eed",
    "葱油拌面" to "1569718212165-3a8278d5f624",
    "银耳莲子羹" to "1488477181944-88cc8c3b7b23",
    "白灼虾" to "1559737558-2f5a81b3f5b7",
    "可乐鸡翅" to "1598103442097-8b57067470e8",
    "酸辣土豆丝" to "1504674900247-0877df9cc836",
    "皮蛋瘦肉粥" to "1533089867887-5b3a1f6a0e0a",
    "清炒菠菜" to "1540420773420-3366772f4999",
    "香菇青菜" to "1512621776951-a57141f2eefd",
    "酸奶水果杯" to "1488477181944-88cc8c3b7b23",
)

private val categoryPhotoId = mapOf(
    "家常" to "1504674900247-0877df9cc836",
    "荤菜" to "1432139509613-5c4255815697",
    "素菜" to "1540420773420-3366772f4999",
    "汤羹" to "1547592166-23ac45744acd",
    "冷菜" to "1512621776951-a57141f2eefd",
    "主食" to "1516684669134-de6f7c973a1f",
    "甜品" to "1488477181944-88cc8c3b7b23",
)
