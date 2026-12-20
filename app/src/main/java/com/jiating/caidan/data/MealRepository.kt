package com.jiating.caidan.data

import androidx.room.withTransaction
import com.jiating.caidan.data.local.MealDatabase
import com.jiating.caidan.data.local.MealEntryEntity
import com.jiating.caidan.domain.AppSettings
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.data.local.MemberCanCookEntity
import com.jiating.caidan.domain.FridgeItem
import com.jiating.caidan.domain.MealEntry
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.MemberCanCook
import com.jiating.caidan.domain.SaveFridgeResult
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

class MealRepository(
    private val db: MealDatabase,
    private val appContext: android.content.Context? = null,
) {
    private val seedMutex = Mutex()
    private var seeded = false

    fun observeDishes(): Flow<List<Dish>> =
        db.dishDao().observeAll().map { rows -> rows.map { it.toDomain() } }

    fun observeMembers(): Flow<List<Member>> =
        db.memberDao().observe().map { rows -> rows.map { it.toDomain() } }

    fun observeEntries(weekStart: LocalDate): Flow<List<MealEntry>> =
        db.mealDao().observeWeek(weekStart.toEpochDay()).map { rows -> rows.map { it.toDomain() } }

    fun observeSettings(): Flow<AppSettings> =
        db.settingsDao().observe().map { entity -> entity?.toDomain() ?: AppSettings.Default }

    fun observeFridge(): Flow<List<FridgeItem>> =
        db.fridgeDao().observe().map { rows -> rows.map { it.toDomain() } }

    suspend fun getDish(id: Long): Dish? = db.dishDao().get(id)?.toDomain()

    suspend fun listFridge(): List<FridgeItem> =
        db.fridgeDao().list().map { it.toDomain() }

    suspend fun listDishesOnce(): List<Dish> =
        db.dishDao().getAll().map { it.toDomain() }

    suspend fun entriesForWeek(weekStart: LocalDate): List<MealEntry> =
        db.mealDao().entriesFor(weekStart.toEpochDay()).map { it.toDomain() }

    suspend fun getMember(id: Long): Member? = db.memberDao().get(id)?.toDomain()

    suspend fun currentSettings(): AppSettings =
        db.settingsDao().current()?.toDomain() ?: AppSettings.Default

    suspend fun seedIfNeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (db.dishDao().count() == 0) {
                val howToCook = appContext?.let { ctx ->
                    runCatching {
                        com.jiating.caidan.data.howtocook.HowToCookImporter.loadRankedFromAssets(ctx)
                            .map { com.jiating.caidan.data.howtocook.HowToCookImporter.toDish(it) }
                    }.getOrDefault(emptyList())
                }.orEmpty()
                db.insertSeed(WeekCalendar.thisWeekStart(), howToCookDishes = howToCook)
            } else if (db.settingsDao().current() == null) {
                db.settingsDao().upsert(AppSettings.Default.toEntity())
            }
            db.seedFridgeIfEmpty()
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

    fun observeMemberCanCook(): Flow<List<MemberCanCook>> =
        db.memberCanCookDao().observeAll().map { rows -> rows.map { it.toDomain() } }

    /** 任意家人会做的菜谱 id（推送优先用）。 */
    suspend fun dishIdsAnyoneCanCook(): Set<Long> =
        db.memberCanCookDao().allDishIds().toSet()

    /**
     * 切换某家人对某菜是否会做：有记录则删除，无记录则插入。
     * @return 切换后是否为「会做」
     */
    suspend fun toggleMemberCanCook(memberId: Long, dishId: Long): Boolean {
        if (memberId == 0L || dishId == 0L) return false
        val exists = db.memberCanCookDao().exists(memberId, dishId) > 0
        return if (exists) {
            db.memberCanCookDao().delete(memberId, dishId)
            false
        } else {
            db.memberCanCookDao().insert(MemberCanCookEntity(memberId, dishId))
            true
        }
    }

    suspend fun memberCanCookDish(memberId: Long, dishId: Long): Boolean =
        memberId != 0L && dishId != 0L && db.memberCanCookDao().exists(memberId, dishId) > 0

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

    suspend fun saveFridgeItem(item: FridgeItem): SaveFridgeResult {
        val trimmedName = item.name.trim()
        if (trimmedName.isBlank()) return SaveFridgeResult.BlankName
        val trimmed = item.copy(
            name = trimmedName,
            unit = item.unit.ifBlank { "适量" },
            amount = if (item.unit == "适量" || item.unit.isBlank()) null else item.amount,
            category = item.resolvedCategory(),
        )
        val key = trimmed.nameKey()
        val duplicate = db.fridgeDao().findDuplicateByNameKey(key, excludeId = trimmed.id)
        if (duplicate != null) return SaveFridgeResult.DuplicateName
        val entity = trimmed.toEntity()
        val id = if (entity.id == 0L) {
            db.fridgeDao().insert(entity)
        } else {
            db.fridgeDao().update(entity)
            entity.id
        }
        return SaveFridgeResult.Saved(id)
    }

    suspend fun deleteFridgeItem(id: Long) {
        db.fridgeDao().delete(id)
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

    suspend fun setMealRemindersEnabled(enabled: Boolean) {
        updateSettings { it.copy(mealRemindersEnabled = enabled) }
    }

    suspend fun setBreakfastReminderEnabled(enabled: Boolean) {
        updateSettings { it.copy(breakfastReminderEnabled = enabled) }
    }

    suspend fun setLunchReminderEnabled(enabled: Boolean) {
        updateSettings { it.copy(lunchReminderEnabled = enabled) }
    }

    suspend fun setDinnerReminderEnabled(enabled: Boolean) {
        updateSettings { it.copy(dinnerReminderEnabled = enabled) }
    }

    suspend fun setLiquidGlassDynamics(enabled: Boolean) {
        updateSettings { it.copy(liquidGlassDynamics = enabled) }
    }
}
