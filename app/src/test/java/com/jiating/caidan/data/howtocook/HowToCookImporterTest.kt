package com.jiating.caidan.data.howtocook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HowToCookImporterTest {
    @Test
    fun parseCatalogKeepsMediaUrlsAndRanksRiceFirst() {
        val json = """
            {
              "recipes": [
                {
                  "name": "紫菜蛋花汤",
                  "category": "汤羹",
                  "minutes": 10,
                  "note": "清淡汤",
                  "steps": "水开下紫菜",
                  "ingredients": [{"name":"紫菜","amount":5,"unit":"克"}],
                  "imageUrl": "",
                  "videoUrl": "",
                  "tags": ["HowToCook"],
                  "riceScore": 0,
                  "servings": 2
                },
                {
                  "name": "鱼香茄子",
                  "category": "荤菜",
                  "sourcePath": "meat_dish/鱼香茄子/鱼香茄子.md",
                  "minutes": 30,
                  "note": "非常下饭",
                  "steps": "炸茄子后收汁",
                  "ingredients": [{"name":"茄子","amount":2,"unit":"根"},{"name":"肉末","amount":20,"unit":"克"}],
                  "imageUrl": "https://raw.githubusercontent.com/Anduin2017/HowToCook/master/dishes/meat_dish/%E9%B1%BC%E9%A6%99%E8%8C%84%E5%AD%90/yxqz1.jpg",
                  "videoUrl": "https://www.bilibili.com/video/BV14s4y1c76H",
                  "tags": ["HowToCook","下饭"],
                  "riceScore": 44,
                  "servings": 2
                }
              ]
            }
        """.trimIndent()

        val ranked = HowToCookImporter.rank(HowToCookImporter.parseCatalog(json))
        assertEquals("鱼香茄子", ranked.first().name)
        assertTrue(ranked.first().imageUrl.startsWith("https://"))
        assertTrue(ranked.first().videoUrl.contains("bilibili"))

        val dish = HowToCookImporter.toDish(ranked.first())
        assertEquals(2, dish.ingredients.size)
        assertEquals("茄子", dish.ingredients.first().name)
        assertTrue(dish.imageUrl.isNotBlank())
        assertTrue(dish.videoUrl.isNotBlank())
    }

    @Test
    fun markdownParserExtractsVideoAndIngredients() {
        val md = """
            # 水煮鱼的做法

            预估烹饪难度：★★★★

            ## 必备原料和工具
            - 草鱼
            - 豆芽

            ## 计算
            - 草鱼 = 1 条（约 750g）
            - 豆芽 = 200g

            ## 操作
            1. 鱼片腌制
            2. 配米饭一起吃更下饭

            ## 附加内容
            - 参考：[How to Fillet a Fish](https://www.youtube.com/watch?v=uXSgGtMkgro)
        """.trimIndent()
        val draft = HowToCookMarkdownParser.parse(md, "aquatic/水煮鱼.md")!!
        assertEquals("水煮鱼", draft.name)
        assertEquals("https://www.youtube.com/watch?v=uXSgGtMkgro", draft.videoUrl)
        assertTrue(draft.ingredients.any { it.name == "草鱼" })
        assertTrue(draft.riceScore() > 0)
    }
}
