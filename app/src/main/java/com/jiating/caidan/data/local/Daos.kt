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

    @Query("UPDATE dishes SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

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
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observe(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun current(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: SettingsEntity)
}

@Dao
interface FridgeDao {
    @Query("SELECT * FROM fridge_items ORDER BY name")
    fun observe(): Flow<List<FridgeItemEntity>>

    @Query("SELECT * FROM fridge_items ORDER BY name")
    suspend fun list(): List<FridgeItemEntity>

    @Query("SELECT COUNT(*) FROM fridge_items")
    suspend fun count(): Int

    @Query("SELECT * FROM fridge_items WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): FridgeItemEntity?

    @Query(
        """
        SELECT * FROM fridge_items
        WHERE nameKey = :nameKey AND id != :excludeId
        LIMIT 1
        """,
    )
    suspend fun findDuplicateByNameKey(nameKey: String, excludeId: Long): FridgeItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FridgeItemEntity>)

    @Insert
    suspend fun insert(item: FridgeItemEntity): Long

    @Update
    suspend fun update(item: FridgeItemEntity)

    @Query("DELETE FROM fridge_items WHERE id = :id")
    suspend fun delete(id: Long)
}
