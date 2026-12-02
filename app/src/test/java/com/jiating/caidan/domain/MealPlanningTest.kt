package com.jiating.caidan.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPlanningTest {
    @Test
    fun wednesdayBelongsToThatWeeksMonday() {
        val wednesday = LocalDate.of(2026, 12, 2)
        assertEquals(LocalDate.of(2026, 11, 30), WeekCalendar.mondayOf(wednesday))
    }

    @Test
    fun sundayStaysInTheSameWeek() {
        assertEquals(LocalDate.of(2026, 11, 30), WeekCalendar.mondayOf(LocalDate.of(2026, 12, 6)))
        assertEquals("11月30日至12月6日", WeekCalendar.formatRange(LocalDate.of(2026, 11, 30)))
    }

    @Test
    fun emptyTodayOpensTheFirstPlannedDay() {
        val thursday = LocalDate.of(2026, 12, 3)
        val monday = LocalDate.of(2026, 11, 30)
        val selected = WeekCalendar.defaultSelectedDate(thursday, monday, setOf(1, 2, 3, 5, 6, 7))
        assertEquals(monday, selected)
    }

    @Test
    fun todayWinsWhenItAlreadyHasMeals() {
        val monday = LocalDate.of(2026, 11, 30)
        val selected = WeekCalendar.defaultSelectedDate(monday, monday, setOf(1, 2))
        assertEquals(monday, selected)
    }

    @Test
    fun spicyTagConflictsButDryChiliAloneDoesNot() {
        val mom = member(1, "林妈妈", listOf("辣", "海鲜"))
        val gongbao = dish("宫保鸡丁", listOf("辣", "坚果"), listOf("鸡胸肉", "花生米"))
        val potato = dish("青椒土豆丝", listOf("素食", "清淡"), listOf("土豆", "青椒", "干辣椒"))
        assertEquals(listOf("不能吃辣"), conflictsFor(gongbao, listOf(mom)).map { it.reason })
        assertTrue(conflictsFor(potato, listOf(mom)).isEmpty())
    }

    @Test
    fun yuxiangDoesNotCountAsSeafood() {
        val mom = member(1, "林妈妈", listOf("辣", "海鲜"))
        val dish = dish("鱼香肉丝", listOf("辣", "猪肉"), listOf("猪里脊", "胡萝卜", "泡椒", "青椒"))
        val conflicts = conflictsFor(dish, listOf(mom))
        assertEquals(listOf("不能吃辣"), conflicts.map { it.reason })
    }

    @Test
    fun peanutAndCilantroAndScallionAreDetectedFromIngredients() {
        val child = member(3, "小林", listOf("坚果", "香菜", "葱"))
        val peanuts = dish("宫保鸡丁", emptyList(), listOf("花生米"))
        val porridge = dish("皮蛋瘦肉粥", emptyList(), listOf("大米", "香菜"))
        val onion = dish("番茄牛腩", emptyList(), listOf("洋葱", "牛腩"))
        val scallion = dish("小葱拌豆腐", listOf("素食"), listOf("小葱", "嫩豆腐"))
        assertEquals("不能吃坚果", conflictsFor(peanuts, listOf(child)).single().reason)
        assertEquals("不吃香菜", conflictsFor(porridge, listOf(child)).single().reason)
        assertTrue(conflictsFor(onion, listOf(child)).none { it.flag == "葱" })
        assertEquals("不吃葱", conflictsFor(scallion, listOf(child)).single().reason)
    }

    @Test
    fun vegetarianSkipsEggsButCatchesMeat() {
        val veg = member(4, "素食的阿姨", listOf("素食"))
        val eggs = dish("番茄炒蛋", listOf("素食", "鸡蛋"), listOf("鸡蛋", "番茄"))
        val pork = dish("红烧肉", listOf("猪肉"), listOf("五花肉"))
        val broccoli = dish("蒜蓉西兰花", listOf("素食"), listOf("西兰花", "蒜"))
        assertTrue(conflictsFor(eggs, listOf(veg)).isEmpty())
        assertEquals("吃素", conflictsFor(pork, listOf(veg)).single().reason)
        assertTrue(conflictsFor(broccoli, listOf(veg)).isEmpty())
    }

    @Test
    fun weekConflictsKeepDayAndMealOrder() {
        val mom = member(1, "林妈妈", listOf("辣"))
        val dishes = mapOf(
            1L to dish("鱼香肉丝", listOf("辣"), listOf("猪里脊")).copy(id = 1),
            2L to dish("蒜蓉西兰花", listOf("素食"), listOf("西兰花")).copy(id = 2),
        )
        val entries = listOf(
            MealEntry(1, LocalDate.of(2026, 11, 30), 3, MealType.LUNCH, 1, 3),
            MealEntry(2, LocalDate.of(2026, 11, 30), 1, MealType.DINNER, 2, 3),
            MealEntry(3, LocalDate.of(2026, 11, 30), 1, MealType.LUNCH, 1, 3),
        )
        val conflicts = collectPlanConflicts(entries, dishes, listOf(mom))
        assertEquals(listOf(1, 3), conflicts.map { it.dayOfWeek })
        assertEquals(listOf(MealType.LUNCH, MealType.LUNCH), conflicts.map { it.meal })
    }

    @Test
    fun shoppingMergesScalesAndSkipsWater() {
        val rice = Ingredient(0, "大米", 200.0, "克")
        val water = Ingredient(0, "水", 260.0, "毫升")
        val lines = ShoppingListBuilder.build(
            listOf(
                PlannedDish("米饭", 2, 3, listOf(rice, water)),
                PlannedDish("米饭", 2, 3, listOf(rice)),
            ),
        )
        assertEquals(listOf("大米"), lines.map { it.name })
        assertEquals(600.0, lines.single().amount!!, 0.01)
        assertEquals("克", lines.single().unit)
        assertEquals(listOf("米饭"), lines.single().sourceDishes)
    }

    @Test
    fun countUnitsRoundHalfUpAndSeasoningKeepsDecimals() {
        val eggs = ShoppingListBuilder.build(
            listOf(PlannedDish("番茄炒蛋", 2, 3, listOf(Ingredient(0, "鸡蛋", 3.0, "个")))),
        ).single()
        assertEquals(5.0, eggs.amount!!, 0.01)
        val salt = ShoppingListBuilder.build(
            listOf(
                PlannedDish("A", 2, 3, listOf(Ingredient(0, "盐", 2.0, "克"))),
                PlannedDish("B", 2, 3, listOf(Ingredient(0, "盐", 1.0, "克"))),
            ),
        ).single()
        assertEquals(4.5, salt.amount!!, 0.01)
        assertEquals("4.5克", Quantities.format(salt.amount, salt.unit))
    }

    @Test
    fun appropriateAmountsCollapseAndUnitsStaySeparate() {
        val scallion = ShoppingListBuilder.build(
            listOf(
                PlannedDish("蒸蛋羹", 2, 2, listOf(Ingredient(0, "小葱", null, "适量"))),
                PlannedDish("紫菜蛋花汤", 2, 3, listOf(Ingredient(0, "小葱", null, "根"))),
            ),
        ).single { it.name == "小葱" }
        assertNull(scallion.amount)
        assertEquals("适量", scallion.unit)
        assertEquals(listOf("蒸蛋羹", "紫菜蛋花汤"), scallion.sourceDishes)

        val starch = ShoppingListBuilder.build(
            listOf(
                PlannedDish("A", 2, 2, listOf(Ingredient(0, "淀粉", 5.0, "克"))),
                PlannedDish("B", 2, 2, listOf(Ingredient(0, "淀粉", 1.0, "勺"))),
            ),
        )
        assertEquals(2, starch.size)
    }

    @Test
    fun countAndToTasteShareOneRow() {
        val line = ShoppingListBuilder.build(
            listOf(
                PlannedDish("红烧肉", 2, 2, listOf(Ingredient(0, "小葱", 2.0, "根"))),
                PlannedDish("蒸蛋羹", 2, 2, listOf(Ingredient(0, "小葱", null, "适量"))),
            ),
        ).single { it.name == "小葱" }
        assertEquals(2.0, line.amount!!, 0.01)
        assertEquals("根", line.unit)
        assertTrue(line.alsoToTaste)
        assertEquals(listOf("红烧肉", "蒸蛋羹"), line.sourceDishes)
    }

    @Test
    fun ingredientCategoriesDoNotConfusePeanutsWithRiceOrEggsWithMeat() {
        assertEquals(IngredientCategories.DRY, IngredientCategories.of("花生米"))
        assertEquals(IngredientCategories.EGG_DAIRY, IngredientCategories.of("鸡蛋"))
        assertEquals(IngredientCategories.SEASONING, IngredientCategories.of("香油"))
        assertEquals(IngredientCategories.SEAFOOD, IngredientCategories.of("鲜虾"))
        assertEquals(IngredientCategories.STAPLE, IngredientCategories.of("大米"))
        assertEquals(IngredientCategories.PRODUCE, IngredientCategories.of("西兰花"))
        assertEquals(IngredientCategories.MEAT, IngredientCategories.of("鸡胸肉"))
        assertEquals(IngredientCategories.OTHER, IngredientCategories.of("可乐"))
    }

    @Test
    fun suggestionsOfferSpiceAndNutsWithoutRetaggingExistingOnes() {
        val suggestions = DietaryCatalog.suggestions(listOf("花生米", "干辣椒", "青椒"), setOf("辣"))
        assertTrue("坚果" in suggestions)
        assertTrue("辣" !in suggestions)
    }

    private fun member(id: Long, name: String, restrictions: List<String>) =
        Member(id, name, tastes = "", restrictions = restrictions, note = "")

    private fun dish(name: String, tags: List<String>, ingredients: List<String>) = Dish(
        id = 1,
        name = name,
        category = "家常",
        steps = "",
        timeMinutes = 15,
        tags = tags,
        servings = 2,
        note = "",
        ingredients = ingredients.mapIndexed { index, item ->
            Ingredient(index.toLong(), item, 1.0, "克")
        },
    )
}
