package com.jiating.caidan.data

import androidx.room.withTransaction
import com.jiating.caidan.data.local.MealDatabase
import com.jiating.caidan.data.local.MealEntryEntity
import com.jiating.caidan.data.local.ShoppingItemEntity
import com.jiating.caidan.domain.AppSettings
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.MealEntry
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.PlannedDish
import com.jiating.caidan.domain.ShoppingItem
import com.jiating.caidan.domain.ShoppingListBuilder
import com.jiating.caidan.domain.ThemeMode
import com.jiating.caidan.domain.WeekCalendar
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface CopyWeekResult {
    data class Copied(val count: Int) : CopyWeekResult
    data object SourceEmpty : CopyWeekResult
}

sealed interface GenerateResult {
    data class Done(val count: Int) : GenerateResult
    data object EmptyWeek : GenerateResult
}

class MealRepository(private val db: MealDatabase) {
    private val seedMutex = Mutex()
    private var seeded = false

    fun observeDishes(): Flow<List<Dish>> =
        db.dishDao().observeAll().map { rows -> rows.map { it.toDomain() } }

    fun observeMembers(): Flow<List<Member>> =
        db.memberDao().observe().map { rows -> rows.map { it.toDomain() } }

    fun observeEntries(weekStart: LocalDate): Flow<List<MealEntry>> =
        db.mealDao().observeWeek(weekStart.toEpochDay()).map { rows -> rows.map { it.toDomain() } }

    fun observeShopping(weekStart: LocalDate): Flow<List<ShoppingItem>> =
        db.shoppingDao().observe(weekStart.toEpochDay()).map { rows -> rows.map { it.toDomain() } }

    fun observeSettings(): Flow<AppSettings> =
        db.settingsDao().observe().map { entity -> entity?.toDomain() ?: AppSettings.Default }

    suspend fun getDish(id: Long): Dish? = db.dishDao().get(id)?.toDomain()

    suspend fun getMember(id: Long): Member? = db.memberDao().get(id)?.toDomain()

    suspend fun currentSettings(): AppSettings =
        db.settingsDao().current()?.toDomain() ?: AppSettings.Default

    suspend fun seedIfNeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (db.dishDao().count() == 0) {
                db.insertSeed(WeekCalendar.thisWeekStart())
            } else if (db.settingsDao().current() == null) {
                db.settingsDao().upsert(AppSettings.Default.toEntity())
            }
            seeded = true
        }
    }

    suspend fun saveDish(dish: Dish): Long = db.withTransaction {
        val entity = dish.toEntity()
        val id = if (dish.id == 0L) {
            db.dishDao().insert(entity)
        } else {
            db.dishDao().update(entity)
            db.dishDao().deleteIngredients(dish.id)
            dish.id
        }
        val rows = dish.ingredients
            .filter { it.name.isNotBlank() }
            .mapIndexed { index, ingredient -> ingredient.toEntity(id, index) }
        if (rows.isNotEmpty()) db.dishDao().insertIngredients(rows)
        id
    }

    suspend fun deleteDish(id: Long) {
        db.dishDao().delete(id)
    }

    suspend fun saveMember(member: Member): Long {
        return if (member.id == 0L) {
            val sort = db.memberDao().maxSort() + 1
            db.memberDao().insert(member.toEntity(sort))
        } else {
            val existing = db.memberDao().get(member.id)
            db.memberDao().update(member.toEntity(existing?.sortOrder ?: 0))
            member.id
        }
    }

    suspend fun deleteMember(id: Long) {
        db.memberDao().delete(id)
    }

    suspend fun addMeal(date: LocalDate, meal: MealType, dishId: Long, servings: Int) {
        val week = WeekCalendar.mondayOf(date).toEpochDay()
        val day = date.dayOfWeek.value
        if (db.mealDao().find(week, day, meal.name, dishId) != null) return
        db.mealDao().insert(
            MealEntryEntity(
                weekStart = week,
                dayOfWeek = day,
                mealType = meal.name,
                dishId = dishId,
                servings = servings.coerceIn(1, 20),
            ),
        )
    }

    suspend fun removeEntry(id: Long) {
        db.mealDao().delete(id)
    }

    suspend fun setServings(id: Long, servings: Int) {
        db.mealDao().updateServings(id, servings.coerceIn(1, 20))
    }

    suspend fun copyWeek(from: LocalDate, to: LocalDate): CopyWeekResult = db.withTransaction {
        val source = db.mealDao().entriesFor(from.toEpochDay())
        if (source.isEmpty()) return@withTransaction CopyWeekResult.SourceEmpty
        db.mealDao().clearWeek(to.toEpochDay())
        db.mealDao().insertAll(
            source.map { entry ->
                entry.copy(id = 0, weekStart = to.toEpochDay())
            },
        )
        CopyWeekResult.Copied(source.size)
    }

    suspend fun clearWeek(weekStart: LocalDate): Int = db.withTransaction {
        val count = db.mealDao().countWeek(weekStart.toEpochDay())
        db.mealDao().clearWeek(weekStart.toEpochDay())
        count
    }

    suspend fun generateShopping(weekStart: LocalDate): GenerateResult = db.withTransaction {
        val entries = db.mealDao().entriesFor(weekStart.toEpochDay())
        if (entries.isEmpty()) return@withTransaction GenerateResult.EmptyWeek
        val dishes = db.dishDao().getAll().map { it.toDomain() }.associateBy { it.id }
        val plans = entries.mapNotNull { entry ->
            val dish = dishes[entry.dishId] ?: return@mapNotNull null
            PlannedDish(
                dishName = dish.name,
                recipeServings = dish.servings,
                mealServings = entry.servings,
                ingredients = dish.ingredients,
            )
        }
        if (plans.isEmpty()) return@withTransaction GenerateResult.EmptyWeek
        val drafts = ShoppingListBuilder.build(plans)
        db.shoppingDao().replaceGenerated(
            weekStart.toEpochDay(),
            drafts.map { draft ->
                ShoppingItemEntity(
                    weekStart = weekStart.toEpochDay(),
                    name = draft.name,
                    amount = draft.amount,
                    unit = draft.unit,
                    category = draft.category,
                    checked = false,
                    manual = false,
                    sourceDishes = draft.sourceDishes.pack(),
                    alsoToTaste = draft.alsoToTaste,
                )
            },
        )
        GenerateResult.Done(drafts.size)
    }

    suspend fun setChecked(id: Long, checked: Boolean) {
        db.shoppingDao().setChecked(id, checked)
    }

    suspend fun deleteShoppingItem(id: Long) {
        db.shoppingDao().delete(id)
    }

    suspend fun clearChecked(weekStart: LocalDate) {
        db.shoppingDao().deleteChecked(weekStart.toEpochDay())
    }

    suspend fun addManualItem(weekStart: LocalDate, name: String, amount: Double?, unit: String) {
        val resolvedUnit = if (amount == null || unit == "适量") "适量" else unit
        db.shoppingDao().insert(
            ShoppingItemEntity(
                weekStart = weekStart.toEpochDay(),
                name = name.trim(),
                amount = if (resolvedUnit == "适量") null else amount,
                unit = resolvedUnit,
                category = com.jiating.caidan.domain.IngredientCategories.of(name),
                checked = false,
                manual = true,
                sourceDishes = "",
            ),
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = currentSettings()
        db.settingsDao().upsert(transform(current).toEntity())
    }

    suspend fun setFamilyName(name: String) {
        updateSettings { it.copy(familyName = name.trim().ifBlank { AppSettings.Default.familyName }) }
    }

    suspend fun setDefaultServings(servings: Int) {
        updateSettings { it.copy(defaultServings = servings.coerceIn(1, 12)) }
    }

    suspend fun setTheme(theme: ThemeMode) {
        updateSettings { it.copy(theme = theme) }
    }
}
