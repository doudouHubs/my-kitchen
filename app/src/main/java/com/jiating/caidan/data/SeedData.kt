package com.jiating.caidan.data

import androidx.room.withTransaction
import com.jiating.caidan.data.local.FridgeItemEntity
import com.jiating.caidan.data.local.IngredientEntity
import com.jiating.caidan.data.local.MealDatabase
import com.jiating.caidan.data.local.MealEntryEntity
import com.jiating.caidan.data.local.MemberEntity
import com.jiating.caidan.domain.AppSettings
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.data.local.MemberCanCookEntity
import com.jiating.caidan.domain.DishMastery
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.ThemeMode
import java.time.LocalDate

/**
 * 第一次打开时写入一份能直接用的家常菜单：优先导入 HowToCook 下饭菜，
 * 再补本地示例菜、三位家人，以及本周示例安排。
 * 菜谱按 2 人份写，示例菜单按 3 人份排，生成采购清单时能看到用量被放大。
 */
internal suspend fun MealDatabase.insertSeed(
    weekStart: LocalDate,
    howToCookDishes: List<Dish> = emptyList(),
) {
    withTransaction {
        settingsDao().upsert(
            AppSettings(
                familyName = "林家小厨",
                defaultServings = 3,
                theme = ThemeMode.SYSTEM,
            ).toEntity(),
        )
        val ids = linkedMapOf<String, Long>()

        // HowToCook 已按下饭分数排好序；前几道常见下饭菜稍后记成「家人会做」。
        val canCookNames = setOf(
            "简易红烧肉", "红烧肉", "鱼香茄子", "西红柿炒鸡蛋", "回锅肉",
            "鱼香肉丝", "宫保鸡丁", "麻婆豆腐", "红烧茄子", "糖醋排骨", "可乐鸡翅",
        )
        howToCookDishes.forEach { dish ->
            val toSave = dish.copy(status = if (dish.name in canCookNames) DishMastery.MASTERED else "")
            val dishId = dishDao().insert(toSave.toEntity())
            dishDao().insertIngredients(
                toSave.ingredients.mapIndexed { index, ingredient ->
                    IngredientEntity(
                        dishId = dishId,
                        name = ingredient.name,
                        amount = ingredient.amount,
                        unit = ingredient.unit,
                        sortOrder = index,
                    )
                },
            )
            ids[toSave.name] = dishId
            // 别名：示例菜单仍可用「番茄炒蛋 / 红烧肉」
            when (toSave.name) {
                "西红柿炒鸡蛋" -> ids["番茄炒蛋"] = dishId
                "简易红烧肉" -> ids["红烧肉"] = dishId
            }
        }

        seedDishes.forEach { dish ->
            if (ids.containsKey(dish.name)) return@forEach
            val dishId = dishDao().insert(dish.toEntity())
            dishDao().insertIngredients(
                dish.ingredients.mapIndexed { index, ingredient ->
                    IngredientEntity(
                        dishId = dishId,
                        name = ingredient.name,
                        amount = ingredient.amount,
                        unit = ingredient.unit,
                        sortOrder = index,
                    )
                },
            )
            ids[dish.name] = dishId
        }
        val members = listOf(
            MemberEntity(
                name = "林妈妈",
                tastes = "喜欢清淡、少油，汤要趁热喝",
                restrictions = listOf("辣", "海鲜").pack(),
                note = "虾和蟹会过敏，辣的只能看不能吃",
                avatarKey = "mother_1",
                sortOrder = 0,
            ),
            MemberEntity(
                name = "林爸爸",
                tastes = "爱吃辣，肉菜可以多一点",
                restrictions = emptyList<String>().pack(),
                note = "能吃辣，别做得太咸",
                avatarKey = "father_1",
                sortOrder = 1,
            ),
            MemberEntity(
                name = "小林",
                tastes = "偏好甜口，香菜一律不要",
                restrictions = listOf("坚果", "香菜").pack(),
                note = "花生过敏。宫保鸡丁可以改成黄瓜丁",
                avatarKey = "son_1",
                sortOrder = 2,
            ),
        )
        val memberIds = members.map { memberDao().insert(it) }
        val canCookDishIds = canCookNames.mapNotNull { ids[it] }.distinct()
        if (memberIds.isNotEmpty() && canCookDishIds.isNotEmpty()) {
            memberCanCookDao().insertAll(
                memberIds.flatMap { memberId ->
                    canCookDishIds.map { dishId -> MemberCanCookEntity(memberId, dishId) }
                },
            )
        }
        val epoch = weekStart.toEpochDay()
        seedPlan.forEach { slot ->
            slot.dishes.forEach { dishName ->
                val dishId = ids[dishName] ?: error("示例菜单找不到菜：${dishName}")
                mealDao().insert(
                    MealEntryEntity(
                        weekStart = epoch,
                        dayOfWeek = slot.day,
                        mealType = slot.meal.name,
                        dishId = dishId,
                        servings = 3,
                    ),
                )
            }
        }
        seedFridgeIfEmpty()
    }
}

/** 冰箱为空时写入常见家常食材，便于推送按库存匹配菜谱。 */
internal suspend fun MealDatabase.seedFridgeIfEmpty() {
    if (fridgeDao().count() > 0) return
    val today = LocalDate.now().toEpochDay()
    fridgeDao().upsertAll(
        seedFridgeItems.map { item ->
            FridgeItemEntity(
                name = item.name,
                nameKey = com.jiating.caidan.domain.normalizeFridgeNameKey(item.name),
                amount = item.amount,
                unit = item.unit,
                expiresOnEpochDay = item.daysUntilExpiry?.let { today + it },
                category = com.jiating.caidan.domain.IngredientCategories.of(item.name),
            )
        },
    )
}

private data class FridgeSeed(
    val name: String,
    val amount: Double?,
    val unit: String,
    val daysUntilExpiry: Long?,
)

private val seedFridgeItems = listOf(
    FridgeSeed("鸡蛋", 10.0, "个", 12),
    FridgeSeed("番茄", 4.0, "个", 5),
    FridgeSeed("小葱", 3.0, "根", 4),
    FridgeSeed("大米", 2000.0, "克", null),
    FridgeSeed("五花肉", 400.0, "克", 3),
    FridgeSeed("鸡胸肉", 300.0, "克", 3),
    FridgeSeed("嫩豆腐", 1.0, "块", 4),
    FridgeSeed("西兰花", 1.0, "颗", 4),
    FridgeSeed("黄瓜", 3.0, "根", 6),
    FridgeSeed("土豆", 3.0, "个", 10),
    FridgeSeed("胡萝卜", 2.0, "根", 8),
    FridgeSeed("青椒", 2.0, "个", 5),
    FridgeSeed("蒜", 8.0, "瓣", 14),
    FridgeSeed("姜", 1.0, "块", 14),
    FridgeSeed("大葱", 2.0, "根", 6),
    FridgeSeed("花生米", 100.0, "克", null),
    FridgeSeed("紫菜", 1.0, "包", null),
    FridgeSeed("干木耳", 20.0, "克", null),
    FridgeSeed("排骨", 500.0, "克", 3),
    FridgeSeed("牛腩", 400.0, "克", 3),
    FridgeSeed("猪里脊", 250.0, "克", 3),
    FridgeSeed("隔夜米饭", 300.0, "克", 2),
    FridgeSeed("牛肉末", 100.0, "克", 2),
    FridgeSeed("洋葱", 1.0, "个", 7),
    FridgeSeed("盐", null, "适量", null),
    FridgeSeed("生抽", null, "适量", null),
    FridgeSeed("老抽", null, "适量", null),
    FridgeSeed("香醋", null, "适量", null),
    FridgeSeed("料酒", null, "适量", null),
    FridgeSeed("食用油", null, "适量", null),
    FridgeSeed("香油", null, "适量", null),
    FridgeSeed("白糖", null, "适量", null),
    FridgeSeed("冰糖", 50.0, "克", null),
    FridgeSeed("淀粉", null, "适量", null),
    FridgeSeed("干辣椒", 20.0, "个", null),
    FridgeSeed("花椒", null, "适量", null),
    FridgeSeed("郫县豆瓣酱", null, "适量", null),
    FridgeSeed("泡椒", 30.0, "克", 10),
    FridgeSeed("八角", 5.0, "颗", null),
)

private data class IngredientSeed(val name: String, val amount: Double?, val unit: String)

private data class DishSeed(
    val name: String,
    val category: String,
    val minutes: Int,
    val tags: List<String>,
    val note: String,
    val steps: String,
    val ingredients: List<IngredientSeed>,
)

private data class PlanSeed(val day: Int, val meal: MealType, val dishes: List<String>)

private fun DishSeed.toEntity() = com.jiating.caidan.data.local.DishEntity(
    name = name,
    category = category,
    steps = steps,
    timeMinutes = minutes,
    tags = tags.pack(),
    servings = 2,
    note = note,
    status = "已掌握",
    imageUrl = "",
    videoUrl = "",
)

private fun d(
    name: String,
    category: String,
    minutes: Int,
    tags: String,
    note: String,
    steps: String,
    vararg ingredients: String,
): DishSeed {
    return DishSeed(
        name = name,
        category = category,
        minutes = minutes,
        tags = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        note = note,
        steps = steps,
        ingredients = ingredients.map { raw ->
            val parts = raw.split('|')
            IngredientSeed(
                name = parts[0],
                amount = parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.toDouble(),
                unit = parts.getOrNull(2)?.ifBlank { "适量" } ?: "适量",
            )
        },
    )
}

private val seedDishes = listOf(
    d(
        "番茄炒蛋", "家常", 15, "清淡,鸡蛋,素食,快手", "少放一点糖，孩子也爱吃",
        "鸡蛋打散，加少许盐。\n番茄切块。热油把蛋炒到刚刚凝固，先盛出来。\n再放一点油炒番茄出汁，倒回鸡蛋，加盐和糖，翻匀出锅。",
        "鸡蛋|3|个", "番茄|2|个", "小葱|1|根", "盐|2|克", "白糖|5|克", "食用油|15|毫升",
    ),
    d(
        "米饭", "主食", 30, "清淡,素食", "按家里电饭煲的水位煮就好",
        "大米淘洗两遍。\n加好水，泡十分钟再煮。\n跳闸后焖十分钟再开盖。",
        "大米|200|克",
    ),
    d(
        "红烧肉", "荤菜", 80, "猪肉", "冰糖炒到枣红色就下肉，色正不发苦",
        "五花肉切块，冷水下锅焯一下，洗净。\n少油炒冰糖到枣红色，下肉翻匀。\n加料酒、生抽、老抽、姜和葱，加热水没过肉。\n小火焖四十分钟，最后大火收汁。",
        "五花肉|500|克", "冰糖|20|克", "生抽|30|毫升", "老抽|10|毫升", "料酒|20|毫升",
        "姜|4|片", "小葱|2|根", "八角|2|颗", "食用油|10|毫升",
    ),
    d(
        "宫保鸡丁", "家常", 25, "辣,坚果,快手", "花生过敏就换成黄瓜丁，其他味道不变",
        "鸡胸肉切丁，加生抽和淀粉抓匀。\n花生米炸香或烤箱烤香。\n热油爆香干辣椒和花椒，滑熟鸡丁。\n调入糖、醋和生抽，撒上花生米。",
        "鸡胸肉|300|克", "花生米|50|克", "干辣椒|8|个", "花椒|1|克", "大葱|1|根",
        "姜|3|片", "蒜|3|瓣", "生抽|15|毫升", "香醋|10|毫升", "白糖|12|克", "淀粉|8|克", "食用油|20|毫升",
    ),
    d(
        "麻婆豆腐", "家常", 20, "辣,牛肉", "豆腐先焯水，下锅不容易碎",
        "豆腐切块焯水。\n牛肉末炒散，下豆瓣酱炒出红油。\n放入豆腐和少许水，小火煮三分钟。\n淀粉勾薄芡，撒蒜苗和花椒粉。",
        "嫩豆腐|400|克", "牛肉末|80|克", "郫县豆瓣酱|15|克", "花椒粉|2|克", "蒜苗|2|根",
        "生抽|10|毫升", "淀粉|5|克", "食用油|15|毫升",
    ),
    d(
        "蒜蓉西兰花", "素菜", 12, "素食,清淡,快手", "",
        "西兰花掰小朵，盐水里泡一下，焯水捞出。\n蒜末用温油炒到金黄。\n下西兰花快炒，加盐就出锅。",
        "西兰花|300|克", "蒜|4|瓣", "盐|2|克", "食用油|15|毫升",
    ),
    d(
        "紫菜蛋花汤", "汤羹", 10, "清淡,鸡蛋,素食,快手", "",
        "水烧开，放入紫菜。\n蛋液慢慢淋进去，形成蛋花。\n加盐，淋香油，撒葱花。",
        "紫菜|5|克", "鸡蛋|1|个", "香油|3|毫升", "盐|2|克", "小葱|1|根",
    ),
    d(
        "番茄牛腩", "汤羹", 90, "牛肉", "牛腩要炖到筷子能戳透",
        "牛腩切块焯水。\n番茄和洋葱炒出汁，下牛腩和姜，加热水。\n小火炖一小时，下土豆再炖二十分钟，加盐。",
        "牛腩|400|克", "番茄|2|个", "土豆|1|个", "洋葱|1|个", "姜|4|片", "料酒|15|毫升", "盐|3|克",
    ),
    d(
        "鱼香肉丝", "家常", 25, "辣,猪肉", "这道菜里没有鱼，是泡椒和糖醋的味道",
        "里脊切丝，加淀粉和少许生抽抓匀。木耳泡发。\n糖、醋、生抽调成鱼香汁。\n热油滑散肉丝，盛出。\n炒香泡椒、姜蒜和配菜，倒回肉丝和汁，快速翻匀。",
        "猪里脊|250|克", "胡萝卜|1|根", "干木耳|10|克", "青椒|1|个", "泡椒|20|克",
        "姜|3|片", "蒜|3|瓣", "生抽|15|毫升", "香醋|15|毫升", "白糖|12|克", "淀粉|8|克", "食用油|20|毫升",
    ),
    d(
        "糖醋排骨", "荤菜", 45, "猪肉", "收汁时盯着，糖容易糊",
        "排骨冷水下锅焯去血沫。\n裹薄淀粉，煎到两面微黄。\n加醋、糖、生抽和少许水，中火收到亮汁。",
        "排骨|500|克", "香醋|30|毫升", "白糖|40|克", "生抽|20|毫升", "料酒|15|毫升",
        "姜|4|片", "淀粉|10|克", "食用油|15|毫升",
    ),
    d(
        "凉拌黄瓜", "冷菜", 8, "素食,清淡,快手", "拍碎比切更入味",
        "黄瓜拍裂，切段。\n加蒜末、醋、生抽、香油、盐和糖拌匀。\n腌五分钟再吃。",
        "黄瓜|2|根", "蒜|3|瓣", "香醋|15|毫升", "生抽|10|毫升", "香油|5|毫升", "盐|1|克", "白糖|3|克",
    ),
    d(
        "蛋炒饭", "主食", 15, "鸡蛋,素食,快手", "用隔夜饭，粒粒分明",
        "鸡蛋炒散，盛出。\n米饭下锅炒散，加入胡萝卜丁。\n倒回鸡蛋，加盐和葱花。",
        "隔夜米饭|300|克", "鸡蛋|2|个", "小葱|1|根", "胡萝卜|50|克", "盐|2|克", "食用油|20|毫升",
    ),
    d(
        "红烧茄子", "家常", 25, "素食", "少放油，茄子先煎软再调味",
        "茄子切滚刀块，少油煎到变软。\n蒜末爆香，加生抽、糖和少许水。\n下茄子收汁，撒葱花。",
        "茄子|2|根", "蒜|4|瓣", "生抽|20|毫升", "白糖|8|克", "小葱|1|根", "淀粉|5|克", "食用油|20|毫升",
    ),
    d(
        "冬瓜排骨汤", "汤羹", 60, "猪肉,清淡", "汤色清，盐最后放",
        "排骨焯水。\n加姜和清水，小火炖四十分钟。\n下冬瓜再煮十五分钟，加盐和葱花。",
        "排骨|350|克", "冬瓜|400|克", "姜|4|片", "料酒|10|毫升", "盐|3|克", "小葱|1|根",
    ),
    d(
        "青椒土豆丝", "家常", 15, "素食,清淡,快手", "只放两颗干辣椒提香，默认不当作辣菜",
        "土豆切丝，清水泡去淀粉。\n热油爆香干辣椒，下土豆丝和青椒。\n沿锅边淋醋，加盐，断生就出锅。",
        "土豆|2|个", "青椒|1|个", "干辣椒|2|个", "香醋|8|毫升", "盐|2|克", "食用油|15|毫升",
    ),
    d(
        "蒸蛋羹", "家常", 15, "鸡蛋,清淡,素食", "蛋液过筛，蒸出来才嫩",
        "鸡蛋打散，加入温水搅匀，过筛，加盐。\n盖上盘子或保鲜膜，蒸十分钟。\n淋香油和生抽，撒葱花。",
        "鸡蛋|3|个", "盐|1|克", "香油|2|毫升", "生抽|5|毫升", "小葱||适量",
    ),
    d(
        "葱油拌面", "主食", 15, "素食", "葱要浇到焦香，不要炸黑",
        "面条煮熟，过一下凉水。\n小葱切段，热油浇到焦香。\n加生抽和糖，趁热拌面。",
        "面条|200|克", "小葱|3|根", "生抽|20|毫升", "白糖|3|克", "食用油|30|毫升",
    ),
    d(
        "银耳莲子羹", "甜品", 50, "素食,清淡", "银耳煮到出胶就很够",
        "银耳泡发，撕成小朵。莲子提前泡。\n加足水，小火煮四十分钟。\n放冰糖和枸杞，再煮五分钟。",
        "银耳|15|克", "莲子|30|克", "冰糖|20|克", "枸杞|8|克",
    ),
    d(
        "白灼虾", "荤菜", 12, "海鲜,清淡,快手", "虾变红就立刻捞，多煮会老",
        "虾剪须，挑去虾线。\n水里加姜、葱和料酒烧开。\n下虾煮到变红弯曲，马上捞出。配生抽吃。",
        "鲜虾|300|克", "姜|4|片", "小葱|1|根", "料酒|10|毫升",
    ),
    d(
        "可乐鸡翅", "荤菜", 30, "", "收汁时鸡翅要经常翻，避免糊底",
        "鸡翅划两刀，焯水。\n两面煎到微黄。\n倒入可乐和生抽，中火收到裹匀汤汁。",
        "鸡翅中|8|个", "可乐|300|毫升", "生抽|20|毫升", "姜|3|片", "料酒|10|毫升",
    ),
    d(
        "酸辣土豆丝", "家常", 12, "辣,素食,快手", "醋要沿锅边淋，才有酸香",
        "土豆丝泡去淀粉。\n大火爆香干辣椒和蒜片。\n下土豆丝，淋醋，加盐，快速翻炒。",
        "土豆|2|个", "干辣椒|4|个", "香醋|15|毫升", "盐|2|克", "蒜|2|瓣", "食用油|15|毫升",
    ),
    d(
        "皮蛋瘦肉粥", "主食", 45, "猪肉,鸡蛋,清淡,香菜", "不吃香菜就把香菜省略",
        "大米加足水，煮到软烂。\n瘦肉切丝，用少许生抽抓一下。\n粥好后下肉丝和皮蛋丁，加盐。\n淋香油，撒葱花和香菜。",
        "大米|80|克", "皮蛋|2|个", "瘦肉|100|克", "姜|3|片", "盐|2|克", "小葱|1|根", "香菜|5|克", "香油|3|毫升",
    ),
    d(
        "清炒菠菜", "素菜", 8, "素食,清淡,快手", "菠菜根上的泥要多洗两遍",
        "菠菜洗净，切段。\n蒜片爆香，下菠菜大火快炒。\n加盐，出锅前叶子还是碧绿的。",
        "菠菜|300|克", "蒜|2|瓣", "盐|2|克", "食用油|10|毫升",
    ),
    d(
        "香菇青菜", "素菜", 12, "素食,清淡", "",
        "香菇切片，青菜洗净。\n先炒香菇，再下青菜。\n加生抽和盐，快速炒匀。",
        "青菜|300|克", "鲜香菇|6|朵", "蒜|2|瓣", "盐|2|克", "生抽|5|毫升", "食用油|12|毫升",
    ),
    d(
        "酸奶水果杯", "甜品", 5, "素食,乳制品,快手", "当加餐，不用开火",
        "香蕉和草莓切小块。\n淋上原味酸奶即可。",
        "原味酸奶|200|克", "香蕉|1|根", "草莓|6|颗",
    ),
)

private val seedPlan = listOf(
    PlanSeed(1, MealType.BREAKFAST, listOf("皮蛋瘦肉粥", "凉拌黄瓜")),
    PlanSeed(1, MealType.LUNCH, listOf("红烧肉", "米饭", "蒜蓉西兰花")),
    PlanSeed(1, MealType.DINNER, listOf("番茄炒蛋", "紫菜蛋花汤")),
    PlanSeed(2, MealType.BREAKFAST, listOf("蛋炒饭")),
    PlanSeed(2, MealType.LUNCH, listOf("宫保鸡丁", "米饭", "清炒菠菜")),
    PlanSeed(2, MealType.DINNER, listOf("冬瓜排骨汤", "米饭")),
    PlanSeed(3, MealType.LUNCH, listOf("鱼香肉丝", "米饭")),
    PlanSeed(3, MealType.DINNER, listOf("蒸蛋羹", "青椒土豆丝", "米饭")),
    PlanSeed(5, MealType.LUNCH, listOf("番茄牛腩", "米饭")),
    PlanSeed(5, MealType.DINNER, listOf("糖醋排骨", "香菇青菜")),
    PlanSeed(6, MealType.LUNCH, listOf("白灼虾", "凉拌黄瓜", "米饭")),
    PlanSeed(6, MealType.DINNER, listOf("葱油拌面")),
    PlanSeed(6, MealType.SNACK, listOf("银耳莲子羹")),
    PlanSeed(7, MealType.BREAKFAST, listOf("银耳莲子羹")),
    PlanSeed(7, MealType.LUNCH, listOf("红烧茄子", "米饭", "清炒菠菜")),
)
