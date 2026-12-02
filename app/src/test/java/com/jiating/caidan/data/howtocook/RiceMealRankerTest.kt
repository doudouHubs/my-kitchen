package com.jiating.caidan.data.howtocook

import org.junit.Assert.assertTrue
import org.junit.Test

class RiceMealRankerTest {
    @Test
    fun classicRiceMealsRankAboveSoupAndDessert() {
        val dishes = listOf(
            Triple("银耳莲子羹", "甜品", "冰糖煮银耳"),
            Triple("紫菜蛋花汤", "汤羹", "紫菜加水煮开"),
            Triple("鱼香茄子", "荤菜", "茄子软糯吸汁，非常下饭"),
            Triple("回锅肉", "荤菜", "配米饭吃最好"),
            Triple("西红柿炒鸡蛋", "素菜", "家常快手菜"),
        )
        val ranked = RiceMealRanker.sortByRicePreference(
            items = dishes,
            name = { it.first },
            note = { it.third },
            steps = { it.third },
            category = { it.second },
        ).map { it.first }

        assertTrue(ranked.indexOf("回锅肉") < ranked.indexOf("紫菜蛋花汤"))
        assertTrue(ranked.indexOf("鱼香茄子") < ranked.indexOf("银耳莲子羹"))
        assertTrue(ranked.indexOf("西红柿炒鸡蛋") < ranked.indexOf("银耳莲子羹"))
        assertTrue(
            RiceMealRanker.score("简易红烧肉", "搭配米饭特别过瘾", "", "荤菜") >
                RiceMealRanker.score("酸奶水果杯", "当加餐", "", "甜品"),
        )
    }

    @Test
    fun keywordsInNameAndStepsIncreaseScore() {
        val plain = RiceMealRanker.score("清炒时蔬", "焯水快炒", "焯水后翻炒", "素菜")
        val rice = RiceMealRanker.score("农家小炒", "特别下饭", "配米饭一起吃", "荤菜")
        assertTrue(rice > plain)
    }
}
