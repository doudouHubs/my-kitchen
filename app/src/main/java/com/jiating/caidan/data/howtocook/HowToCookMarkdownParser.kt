package com.jiating.caidan.data.howtocook

/**
 * 解析 HowToCook 单份 Markdown：名称、难度、食材、步骤、图片相对路径、视频外链。
 */
object HowToCookMarkdownParser {
    private val titleRegex = Regex("""^#\s+(.+?)的做法\s*$""", RegexOption.MULTILINE)
    private val starsRegex = Regex("""预估烹饪难度：([★☆]+)""")
    private val imageRegex = Regex("""!\[([^\]]*)\]\(([^)\s]+)\)""")
    private val linkRegex = Regex("""\[([^\]]*)\]\((https?://[^)\s]+)\)""")
    private val bulletRegex = Regex("""^\s*[-\*]\s+(.+)$""", RegexOption.MULTILINE)

    fun parse(markdown: String, sourcePath: String = ""): HowToCookRecipeDraft? {
        val name = titleRegex.find(markdown)?.groupValues?.get(1)?.trim().orEmpty()
        if (name.isBlank()) return null
        val stars = starsRegex.find(markdown)?.groupValues?.get(1)?.count { it == '★' } ?: 3
        val intro = parseIntro(markdown)
        val steps = cleanImages(section(markdown, "操作")).ifBlank { intro }
        val ingredients = parseIngredients(markdown)
        val imageRel = imageRegex.findAll(markdown).map { it.groupValues[2] }.firstOrNull().orEmpty()
        val videoUrl = parseVideoUrl(markdown)
        val category = categoryFromPath(sourcePath)
        return HowToCookRecipeDraft(
            name = name,
            category = category,
            sourcePath = sourcePath,
            minutes = estimateMinutes(markdown, stars),
            difficulty = stars,
            note = intro,
            steps = steps,
            ingredients = ingredients,
            imageRelPath = imageRel,
            videoUrl = videoUrl,
            servings = 2,
        )
    }

    fun parseVideoUrl(markdown: String): String {
        val additional = section(markdown, "附加内容")
        for ((text, url) in linkRegex.findAll(additional).map { it.groupValues[1] to it.groupValues[2] }) {
            val host = url.lowercase()
            if (listOf("bilibili", "b23.tv", "youtube", "youtu.be", "douyin", "t.cn").any { it in host }) {
                return url
            }
            if ("视频" in text) return url
        }
        for ((text, url) in linkRegex.findAll(markdown).map { it.groupValues[1] to it.groupValues[2] }) {
            if ("视频" in text || listOf("bilibili", "youtube", "youtu.be").any { it in url.lowercase() }) {
                return url
            }
        }
        return ""
    }

    private fun parseIntro(markdown: String): String {
        val title = Regex("""^#\s+.+$""", RegexOption.MULTILINE).find(markdown) ?: return ""
        val rest = markdown.substring(title.range.last + 1)
        val cut = Regex("""^(预估烹饪难度|##\s)""", RegexOption.MULTILINE).find(rest)
        val intro = if (cut != null) rest.substring(0, cut.range.first) else rest
        return cleanImages(intro).replace(Regex("""\s+"""), " ").trim().take(200)
    }

    private fun parseIngredients(markdown: String): List<HowToCookIngredientDraft> {
        val calc = section(markdown, "计算")
        val required = section(markdown, "必备原料和工具")
        val useCalc = Regex("""[=:：].*\d""").containsMatchIn(calc)
        val primary = if (useCalc) calc else required
        val items = LinkedHashMap<String, HowToCookIngredientDraft>()
        fun absorb(src: String) {
            for (line in bulletRegex.findAll(src).map { it.groupValues[1] }) {
                val parsed = parseIngredientLine(line) ?: continue
                items.putIfAbsent(parsed.name, parsed)
            }
        }
        absorb(primary)
        if (items.size < 3) absorb(required)
        return items.values.take(30)
    }

    internal fun parseIngredientLine(raw: String): HowToCookIngredientDraft? {
        var line = raw.replace(Regex("""`([^`]+)`"""), "$1")
            .replace('：', ':')
            .replace('＝', '=')
            .replace(Regex("""（可选.*?）|\(可选.*?\)|可选"""), "")
            .trim(' ', '-', ':')
        if (line.isBlank() || line in skipIngredientNames) return null
        if (line.startsWith("如果") || line.startsWith("每次制作") || line.startsWith("注意") ||
            line.startsWith("使用上述") || line.startsWith("注")
        ) {
            return null
        }
        if ('=' in line && Regex("""=\s*.*\d""").containsMatchIn(line)) {
            val parts = line.split('=', limit = 2)
            val name = cleanName(parts[0]) ?: return null
            val amount = Regex("""(\d+(?:\.\d+)?)""").find(parts[1])?.groupValues?.get(1)?.toDoubleOrNull()
            val unit = Regex("""(个|根|片|瓣|勺|颗|只|把|条|块|朵|棵|斤|克|g|ml|毫升|升|支)""", RegexOption.IGNORE_CASE)
                .find(parts[1])?.groupValues?.get(1)
            return HowToCookIngredientDraft(name, amount, normalizeUnit(unit))
        }
        if (':' in line) {
            val parts = line.split(':', limit = 2)
            val name = cleanName(parts[0]) ?: return null
            val amount = Regex("""(\d+(?:\.\d+)?)""").find(parts[1])?.groupValues?.get(1)?.toDoubleOrNull()
            val unit = Regex("""(个|根|片|瓣|勺|颗|只|把|条|块|朵|棵|斤|克|g|ml|毫升|升|支)""", RegexOption.IGNORE_CASE)
                .find(parts[1])?.groupValues?.get(1)
            return HowToCookIngredientDraft(name, amount, normalizeUnit(unit))
        }
        Regex(
            """^(.+?)\s+(\d+(?:\.\d+)?)(?:\s*[~～\-]\s*\d+(?:\.\d+)?)?\s*(个|根|片|瓣|勺|颗|只|把|条|块|朵|棵|斤|克|g|ml|毫升|升|支)\b""",
            RegexOption.IGNORE_CASE,
        ).find(line)?.let { match ->
            val name = cleanName(match.groupValues[1]) ?: return null
            return HowToCookIngredientDraft(
                name,
                match.groupValues[2].toDoubleOrNull(),
                normalizeUnit(match.groupValues[3]),
            )
        }
        val name = cleanName(line.substringBefore('（').substringBefore('(')) ?: return null
        return HowToCookIngredientDraft(name, null, "适量")
    }

    private fun cleanName(raw: String): String? {
        var name = raw.replace(Regex("""^[\-\*\d.\s]+"""), "").trim(' ', ':', '-', '=')
        name = name.replace(Regex("""的用量.*"""), "")
        name = name.replace(Regex("""[（(].*?[）)]"""), "")
        name = name.replace("生抽酱油", "生抽").replace("老抽酱油", "老抽")
        if ('、' in name && name.length > 12) name = name.substringBefore('、')
        name = name.trim()
        if (name.isBlank() || name in skipIngredientNames || name.length !in 2..24) return null
        if (listOf("步骤", "版本", "参考", "注意", "男人", "女人").any { it in name }) return null
        return name
    }

    private fun normalizeUnit(unit: String?): String {
        if (unit.isNullOrBlank()) return "适量"
        return when (unit.lowercase()) {
            "g" -> "克"
            "ml" -> "毫升"
            else -> unit
        }
    }

    private fun section(markdown: String, title: String): String {
        val match = Regex("""^##\s+${Regex.escape(title)}\s*$""", RegexOption.MULTILINE).find(markdown)
            ?: return ""
        val rest = markdown.substring(match.range.last + 1)
        val next = Regex("""^##\s+""", RegexOption.MULTILINE).find(rest)
        return if (next != null) rest.substring(0, next.range.first) else rest
    }

    private fun cleanImages(text: String): String = imageRegex.replace(text, "").trim()

    private fun estimateMinutes(markdown: String, stars: Int): Int {
        Regex("""(\d+(?:\.\d+)?)\s*小时""").find(markdown)?.groupValues?.get(1)?.toDoubleOrNull()?.let {
            return (it * 60).toInt()
        }
        Regex("""(\d+)\s*分钟""").find(markdown)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        return when (stars) {
            1 -> 10
            2 -> 20
            3 -> 30
            4 -> 45
            else -> 60
        }
    }

    private fun categoryFromPath(sourcePath: String): String {
        val key = sourcePath.substringBefore('/')
        return when (key) {
            "meat_dish", "aquatic" -> "荤菜"
            "vegetable_dish" -> "素菜"
            "soup" -> "汤羹"
            "staple" -> "主食"
            "dessert" -> "甜品"
            else -> "家常"
        }
    }

    private val skipIngredientNames = setOf(
        "必须配料", "进阶配料", "可选配料", "可选原料", "主料", "辅料", "配料", "总量",
    )
}

data class HowToCookIngredientDraft(
    val name: String,
    val amount: Double?,
    val unit: String,
)

data class HowToCookRecipeDraft(
    val name: String,
    val category: String,
    val sourcePath: String,
    val minutes: Int,
    val difficulty: Int,
    val note: String,
    val steps: String,
    val ingredients: List<HowToCookIngredientDraft>,
    val imageRelPath: String,
    val videoUrl: String,
    val servings: Int,
) {
    fun imageUrl(): String {
        if (imageRelPath.startsWith("http")) return imageRelPath
        if (imageRelPath.isBlank() || sourcePath.isBlank()) return ""
        val dir = sourcePath.substringBeforeLast('/', missingDelimiterValue = "")
        val file = imageRelPath.removePrefix("./")
        val joined = if (dir.isBlank()) file else "$dir/$file"
        val encoded = joined.split('/').joinToString("/") { segment ->
            java.net.URLEncoder.encode(segment, Charsets.UTF_8).replace("+", "%20")
        }
        return "https://raw.githubusercontent.com/Anduin2017/HowToCook/master/dishes/$encoded"
    }

    fun riceScore(): Int = RiceMealRanker.score(name, note, steps, category)
}
