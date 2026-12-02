package com.jiating.caidan.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class DishWithIngredients(
    @Embedded val dish: DishEntity,
    @Relation(parentColumn = "id", entityColumn = "dishId")
    val ingredients: List<IngredientEntity>,
)

@Dao
interface DishDao {
    @Transaction
    @Query("SELECT * FROM dishes")
    fun observeAll(): Flow<List<DishWithIngredients>>

    @Transaction
    @Query("SELECT * FROM dishes WHERE id = :id")
    suspend fun get(id: Long): DishWithIngredients?

    @Transaction
    @Query("SELECT * FROM dishes")
    suspend fun getAll(): List<DishWithIngredients>

    @Query("SELECT COUNT(*) FROM dishes")
    suspend fun count(): Int

    @Insert
    suspend fun insert(dish: DishEntity): Long

    @Update
    suspend fun update(dish: DishEntity)

    @Query("DELETE FROM ingredients WHERE dishId = :dishId")
    suspend fun deleteIngredients(dishId: Long)

    @Insert
    suspend fun insertIngredients(items: List<IngredientEntity>)

    @Query("DELETE FROM dishes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface MealDao {
    @Query("SELECT * FROM meal_entries WHERE weekStart = :weekStart")
    fun observeWeek(weekStart: Long): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE weekStart = :weekStart")
    suspend fun entriesFor(weekStart: Long): List<MealEntryEntity>

    @Query(
        """
        SELECT * FROM meal_entries
        WHERE weekStart = :weekStart AND dayOfWeek = :dayOfWeek AND mealType = :mealType AND dishId = :dishId
        LIMIT 1
        """,
    )
    suspend fun find(weekStart: Long, dayOfWeek: Int, mealType: String, dishId: Long): MealEntryEntity?

    @Insert
    suspend fun insert(entry: MealEntryEntity): Long

    @Insert
    suspend fun insertAll(entries: List<MealEntryEntity>)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE meal_entries SET servings = :servings WHERE id = :id")
    suspend fun updateServings(id: Long, servings: Int)

    @Query("DELETE FROM meal_entries WHERE weekStart = :weekStart")
    suspend fun clearWeek(weekStart: Long)

    @Query("SELECT COUNT(*) FROM meal_entries WHERE weekStart = :weekStart")
    suspend fun countWeek(weekStart: Long): Int
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM members ORDER BY sortOrder, id")
    fun observe(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE id = :id")
    suspend fun get(id: Long): MemberEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM members")
    suspend fun maxSort(): Int

    @Insert
    suspend fun insert(member: MemberEntity): Long

    @Update
    suspend fun update(member: MemberEntity)

    @Query("DELETE FROM members WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
abstract class ShoppingDao {
    @Query("SELECT * FROM shopping_items WHERE weekStart = :weekStart")
    abstract fun observe(weekStart: Long): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE weekStart = :weekStart")
    abstract suspend fun listOnce(weekStart: Long): List<ShoppingItemEntity>

    @Query("DELETE FROM shopping_items WHERE weekStart = :weekStart AND manual = 0")
    abstract suspend fun deleteGenerated(weekStart: Long)

    @Insert
    abstract suspend fun insertAll(items: List<ShoppingItemEntity>)

    @Insert
    abstract suspend fun insert(item: ShoppingItemEntity): Long

    @Query("UPDATE shopping_items SET checked = :checked WHERE id = :id")
    abstract suspend fun setChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("DELETE FROM shopping_items WHERE weekStart = :weekStart AND checked = 1")
    abstract suspend fun deleteChecked(weekStart: Long)

    @Transaction
    open suspend fun replaceGenerated(weekStart: Long, items: List<ShoppingItemEntity>) {
        val previous = listOnce(weekStart)
        val checkedKeys = previous
            .filter { !it.manual && it.checked }
            .map { it.name to it.unit }
            .toSet()
        deleteGenerated(weekStart)
        if (items.isNotEmpty()) {
            insertAll(
                items.map { item ->
                    item.copy(checked = (item.name to item.unit) in checkedKeys)
                },
            )
        }
    }
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observe(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun current(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: SettingsEntity)
}
