package com.jiating.caidan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FridgeVisionParserTest {
    @Test
    fun parsesJsonArray() {
        val raw = """
            [{"name":"鸡蛋","unit":"个","amount":6,"confidence":0.92},
             {"name":"番茄","unit":"个","amount":2,"confidence":0.8}]
        """.trimIndent()
        val foods = FridgeVisionParser.parse(raw)
        assertEquals(2, foods.size)
        assertEquals("鸡蛋", foods[0].name)
        assertEquals("个", foods[0].unit)
        assertEquals(6.0, foods[0].defaultAmount)
        assertEquals(0.92f, foods[0].confidence, 0.001f)
        assertEquals("番茄", foods[1].name)
    }

    @Test
    fun parsesMarkdownFenceAndFiltersGeneric() {
        val raw = """
            识别结果如下：
            ```json
            [
              {"name":"五花肉","unit":"克","amount":300,"confidence":0.88},
              {"name":"食材","unit":"适量","confidence":0.5},
              {"name":"大葱","unit":"根","amount":2,"confidence":0.7}
            ]
            ```
        """.trimIndent()
        val foods = FridgeVisionParser.parse(raw)
        assertEquals(listOf("五花肉", "大葱"), foods.map { it.name })
    }

    @Test
    fun parsesWrappedObject() {
        val raw = """{"items":[{"name":"牛奶","unit":"毫升","amount":250,"confidence":0.9}]}"""
        val foods = FridgeVisionParser.parse(raw)
        assertEquals(1, foods.size)
        assertEquals("牛奶", foods[0].name)
        assertEquals(250.0, foods[0].defaultAmount)
    }

    @Test
    fun returnsEmptyOnGarbage() {
        assertTrue(FridgeVisionParser.parse("").isEmpty())
        assertTrue(FridgeVisionParser.parse("不是 json").isEmpty())
    }
}
