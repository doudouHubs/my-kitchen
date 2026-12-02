package com.jiating.caidan.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object Quantities {
    val countUnits = setOf("个", "根", "片", "瓣", "勺", "颗", "只", "把", "条", "块", "朵", "棵", "份")

    fun parse(text: String): Double? {
        val cleaned = text.trim()
            .replace('，', '.')
            .replace(',', '.')
            .replace(" ", "")
        if (cleaned.isEmpty() || cleaned == "适量") return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (!value.isFinite()) return null
        return value
    }

    fun isValidAmount(text: String, unit: String): Boolean {
        if (unit == "适量") return true
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed == "适量") return true
        val value = parse(trimmed) ?: return false
        return value >= 0
    }

    fun formatNumber(amount: Double): String {
        val rounded = round(amount * 10) / 10.0
        return if (abs(rounded - rounded.toInt()) < 0.05) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.CHINA, "%.1f", rounded)
        }
    }

    fun format(amount: Double?, unit: String): String {
        if (amount == null || unit.isBlank() || unit == "适量") return "适量"
        return formatNumber(amount) + unit
    }
}

fun Ingredient.display(): String {
    val quantity = Quantities.format(amount, unit)
    return if (quantity == "适量") "$name 适量" else "$name $quantity"
}
