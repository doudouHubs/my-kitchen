package com.jiating.caidan.data.howtocook

import android.content.Context
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.DishMastery
import com.jiating.caidan.domain.Ingredient
import org.json.JSONObject

/**
 * 从 assets 预制的 HowToCook JSON 导入菜谱；导入前按下饭菜分数排序。
 */
object HowToCookImporter {
    const val ASSET_PATH = "howtocook/recipes.json"

    fun loadRankedFromAssets(context: Context): List<HowToCookRecipeJson> {
        val text = context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return rank(parseCatalog(text))
    }

    fun parseCatalog(jsonText: String): List<HowToCookRecipeJson> {
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("recipes") ?: return emptyList()
        val out = ArrayList<HowToCookRecipeJson>(array.length())
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val ingredientsJson = item.getJSONArray("ingredients")
            val ingredients = ArrayList<HowToCookIngredientDraft>(ingredientsJson.length())
            for (j in 0 until ingredientsJson.length()) {
                val row = ingredientsJson.getJSONObject(j)
                ingredients += HowToCookIngredientDraft(
                    name = row.getString("name"),
                    amount = if (row.isNull("amount")) null else row.getDouble("amount"),
                    unit = row.optString("unit", "适量").ifBlank { "适量" },
                )
            }
            val tagsJson = item.optJSONArray("tags")
            val tags = buildList {
                if (tagsJson != null) {
                    for (t in 0 until tagsJson.length()) add(tagsJson.getString(t))
                }
            }
            out += HowToCookRecipeJson(
                name = item.getString("name"),
                category = item.optString("category", "家常"),
                sourcePath = item.optString("sourcePath", ""),
                minutes = item.optInt("minutes", 30),
                note = item.optString("note", ""),
                steps = item.optString("steps", ""),
                ingredients = ingredients,
                imageUrl = item.optString("imageUrl", ""),
                videoUrl = item.optString("videoUrl", ""),
                tags = tags,
                riceScore = item.optInt("riceScore", 0),
                servings = item.optInt("servings", 2).coerceAtLeast(1),
            )
        }
        return out
    }

    fun rank(recipes: List<HowToCookRecipeJson>): List<HowToCookRecipeJson> {
        return RiceMealRanker.sortByRicePreference(
            items = recipes,
            name = { it.name },
            note = { it.note },
            steps = { it.steps },
            category = { it.category },
        )
    }

    fun toDish(recipe: HowToCookRecipeJson, status: String = DishMastery.NOT_MASTERED): Dish {
        val tags = (recipe.tags + listOfNotNull(
            "HowToCook".takeIf { "HowToCook" !in recipe.tags },
            "下饭".takeIf { recipe.computedRiceScore() >= 10 && "下饭" !in recipe.tags },
        )).distinct()
        return Dish(
            id = 0,
            name = recipe.name,
            category = recipe.category.ifBlank { "家常" },
            steps = recipe.steps,
            timeMinutes = recipe.minutes,
            tags = tags,
            servings = recipe.servings,
            note = recipe.note,
            ingredients = recipe.ingredients.map {
                Ingredient(name = it.name, amount = it.amount, unit = it.unit)
            },
            status = status,
            imageUrl = recipe.imageUrl,
            videoUrl = recipe.videoUrl,
        )
    }
}

data class HowToCookRecipeJson(
    val name: String,
    val category: String,
    val sourcePath: String,
    val minutes: Int,
    val note: String,
    val steps: String,
    val ingredients: List<HowToCookIngredientDraft>,
    val imageUrl: String,
    val videoUrl: String,
    val tags: List<String>,
    val riceScore: Int,
    val servings: Int,
) {
    fun computedRiceScore(): Int = RiceMealRanker.score(name, note, steps, category)
}
