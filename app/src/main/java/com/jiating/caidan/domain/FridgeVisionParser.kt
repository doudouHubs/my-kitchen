package com.jiating.caidan.domain

data class FridgeVisionFood(
    val name: String,
    val unit: String,
    val defaultAmount: Double?,
    val confidence: Float,
)

/**
 * 解析视觉模型返回的中文食材 JSON（允许包在 markdown 代码块里）。
 * 使用轻量解析，避免 JVM 单测依赖 Android org.json 桩。
 */
object FridgeVisionParser {
    private val codeFence = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)
    private val objectRegex = Regex("""\{[^{}]*\}""")

    fun parse(raw: String): List<FridgeVisionFood> {
        val text = raw.trim()
        if (text.isEmpty()) return emptyList()
        val payload = codeFence.find(text)?.groupValues?.getOrNull(1)?.trim()
            ?: extractJsonPayload(text)
            ?: return emptyList()
        val objects = when {
            payload.startsWith("[") -> objectRegex.findAll(payload).map { it.value }.toList()
            payload.startsWith("{") -> {
                val items = extractArrayField(payload, "items")
                    ?: extractArrayField(payload, "foods")
                when {
                    items != null -> objectRegex.findAll(items).map { it.value }.toList()
                    """"name"\s*:""".toRegex().containsMatchIn(payload) -> listOf(payload)
                    else -> emptyList()
                }
            }
            else -> emptyList()
        }
        return objects.mapNotNull(::parseObjectLiteral)
            .distinctBy { it.name }
            .sortedByDescending { it.confidence }
            .take(12)
    }

    private fun extractJsonPayload(text: String): String? {
        val arrayStart = text.indexOf('[')
        val objStart = text.indexOf('{')
        val start = when {
            arrayStart >= 0 && (objStart < 0 || arrayStart < objStart) -> arrayStart
            objStart >= 0 -> objStart
            else -> return null
        }
        val open = text[start]
        val close = if (open == '[') ']' else '}'
        var depth = 0
        for (i in start until text.length) {
            when (text[i]) {
                open -> depth++
                close -> {
                    depth--
                    if (depth == 0) return text.substring(start, i + 1)
                }
            }
        }
        return null
    }

    private fun extractArrayField(obj: String, field: String): String? {
        val key = """"$field"\s*:\s*\[""".toRegex().find(obj) ?: return null
        val start = key.range.last
        var depth = 1
        for (i in (start + 1) until obj.length) {
            when (obj[i]) {
                '[' -> depth++
                ']' -> {
                    depth--
                    if (depth == 0) return obj.substring(start, i + 1)
                }
            }
        }
        return null
    }

    private fun parseObjectLiteral(raw: String): FridgeVisionFood? {
        val name = readString(raw, "name")
            ?: readString(raw, "ingredient")
            ?: readString(raw, "food")
            ?: return null
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed in ignoredNames) return null
        val unit = readString(raw, "unit")?.trim().orEmpty().ifBlank { "适量" }
        val amount = readNumber(raw, "amount") ?: readNumber(raw, "defaultAmount")
        val confidence = (readNumber(raw, "confidence") ?: 0.8).toFloat().coerceIn(0f, 1f)
        return FridgeVisionFood(
            name = trimmed,
            unit = unit,
            defaultAmount = amount,
            confidence = confidence,
        )
    }

    private fun readString(obj: String, key: String): String? {
        val match = """"$key"\s*:\s*"((?:\\.|[^"\\])*)"""".toRegex().find(obj) ?: return null
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
    }

    private fun readNumber(obj: String, key: String): Double? {
        val match = """"$key"\s*:\s*(-?\d+(?:\.\d+)?)""".toRegex().find(obj) ?: return null
        return match.groupValues[1].toDoubleOrNull()
    }

    private val ignoredNames = setOf(
        "食材", "蔬菜", "水果", "食物", "未知", "不明", "包装", "瓶子", "盒子",
    )
}
