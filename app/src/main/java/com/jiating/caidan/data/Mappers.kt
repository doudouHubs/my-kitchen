package com.jiating.caidan.data

import com.jiating.caidan.data.local.DishEntity
import com.jiating.caidan.data.local.DishWithIngredients
import com.jiating.caidan.data.local.FridgeItemEntity
import com.jiating.caidan.data.local.IngredientEntity
import com.jiating.caidan.data.local.MealEntryEntity
import com.jiating.caidan.data.local.MemberEntity
import com.jiating.caidan.data.local.SettingsEntity
import com.jiating.caidan.domain.AppSettings
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.FridgeItem
import com.jiating.caidan.domain.Ingredient
import com.jiating.caidan.domain.MealEntry
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.ThemeMode
import java.time.LocalDate

private const val SEP = "\u001F"

internal fun List<String>.pack(): String = joinToString(SEP)

internal fun String.unpack(): List<String> =
    split(SEP).map { it.trim() }.filter { it.isNotEmpty() }

internal fun DishWithIngredients.toDomain(): Dish {
    return Dish(
        id = dish.id,
        name = dish.name,
        category = dish.category,
        steps = dish.steps,
        timeMinutes = dish.timeMinutes,
        tags = dish.tags.unpack(),
        servings = dish.servings,
        note = dish.note,
        ingredients = ingredients.sortedBy { it.sortOrder }.map { it.toDomain() },
        status = dish.status,
        imageUrl = dish.imageUrl,
        videoUrl = dish.videoUrl,
    )
}

internal fun IngredientEntity.toDomain(): Ingredient {
    return Ingredient(
        id = id,
        name = name,
        amount = amount,
        unit = unit,
    )
}

internal fun Dish.toEntity(): DishEntity {
    return DishEntity(
        id = id,
        name = name,
        category = category,
        steps = steps,
        timeMinutes = timeMinutes,
        tags = tags.pack(),
        servings = servings.coerceAtLeast(1),
        note = note,
        status = status,
        imageUrl = imageUrl,
        videoUrl = videoUrl,
    )
}

internal fun com.jiating.caidan.data.local.MemberCanCookEntity.toDomain() =
    com.jiating.caidan.domain.MemberCanCook(memberId = memberId, dishId = dishId)

internal fun Ingredient.toEntity(dishId: Long, sortOrder: Int): IngredientEntity {
    return IngredientEntity(
        id = 0,
        dishId = dishId,
        name = name.trim(),
        amount = amount,
        unit = unit.ifBlank { "适量" },
        sortOrder = sortOrder,
    )
}

internal fun MealEntryEntity.toDomain(): MealEntry {
    return MealEntry(
        id = id,
        weekStart = LocalDate.ofEpochDay(weekStart),
        dayOfWeek = dayOfWeek,
        mealType = MealType.entries.firstOrNull { it.name == mealType } ?: MealType.LUNCH,
        dishId = dishId,
        servings = servings,
    )
}

internal fun MemberEntity.toDomain(): Member {
    return Member(
        id = id,
        name = name,
        tastes = tastes,
        restrictions = restrictions.unpack(),
        note = note,
        avatarKey = com.jiating.caidan.domain.MemberAvatarCatalog.normalize(avatarKey),
    )
}

internal fun Member.toEntity(sortOrder: Int): MemberEntity {
    return MemberEntity(
        id = id,
        name = name.trim(),
        tastes = tastes.trim(),
        restrictions = restrictions.pack(),
        note = note.trim(),
        avatarKey = com.jiating.caidan.domain.MemberAvatarCatalog.normalize(avatarKey),
        sortOrder = sortOrder,
    )
}


internal fun SettingsEntity.toDomain(): AppSettings {
    return AppSettings(
        familyName = familyName.ifBlank { AppSettings.Default.familyName },
        defaultServings = defaultServings.coerceIn(1, 12),
        theme = ThemeMode.entries.firstOrNull { it.name == theme } ?: ThemeMode.SYSTEM,
        mealRemindersEnabled = mealRemindersEnabled,
        breakfastReminderEnabled = breakfastReminderEnabled,
        lunchReminderEnabled = lunchReminderEnabled,
        dinnerReminderEnabled = dinnerReminderEnabled,
        liquidGlassDynamics = liquidGlassDynamics,
    )
}

internal fun AppSettings.toEntity(): SettingsEntity {
    return SettingsEntity(
        id = 1,
        familyName = familyName.trim().ifBlank { AppSettings.Default.familyName },
        defaultServings = defaultServings.coerceIn(1, 12),
        theme = theme.name,
        mealRemindersEnabled = mealRemindersEnabled,
        breakfastReminderEnabled = breakfastReminderEnabled,
        lunchReminderEnabled = lunchReminderEnabled,
        dinnerReminderEnabled = dinnerReminderEnabled,
        liquidGlassDynamics = liquidGlassDynamics,
    )
}

internal fun FridgeItemEntity.toDomain(): FridgeItem =
    FridgeItem(
        id = id,
        name = name,
        amount = amount,
        unit = unit,
        expiresOnEpochDay = expiresOnEpochDay,
        category = category,
    )

internal fun FridgeItem.toEntity(): FridgeItemEntity =
    FridgeItemEntity(
        id = id,
        name = name.trim(),
        nameKey = nameKey(),
        amount = amount,
        unit = unit.ifBlank { "适量" },
        expiresOnEpochDay = expiresOnEpochDay,
        category = resolvedCategory(),
    )
