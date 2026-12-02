package com.jiating.caidan.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "dishes")
data class DishEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val steps: String,
    val timeMinutes: Int,
    val tags: String,
    val servings: Int,
    val note: String,
    val status: String = "未掌握",
    val imageUrl: String = "",
    val videoUrl: String = "",
)

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = DishEntity::class,
            parentColumns = ["id"],
            childColumns = ["dishId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("dishId")],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dishId: Long,
    val name: String,
    val amount: Double?,
    val unit: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "meal_entries",
    foreignKeys = [
        ForeignKey(
            entity = DishEntity::class,
            parentColumns = ["id"],
            childColumns = ["dishId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("weekStart"), Index("dishId")],
)
data class MealEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekStart: Long,
    val dayOfWeek: Int,
    val mealType: String,
    val dishId: Long,
    val servings: Int,
)

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tastes: String,
    val restrictions: String,
    val note: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "fridge_items",
    indices = [Index(value = ["nameKey"], unique = true)],
)
data class FridgeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** 去首尾空格并小写后的名称，用于不区分大小写的唯一约束。 */
    val nameKey: String = "",
    val amount: Double?,
    val unit: String,
    val expiresOnEpochDay: Long?,
    val category: String = "",
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val familyName: String,
    val defaultServings: Int,
    val theme: String,
    val mealRemindersEnabled: Boolean = true,
    val breakfastReminderEnabled: Boolean = true,
    val lunchReminderEnabled: Boolean = true,
    val dinnerReminderEnabled: Boolean = true,
)
