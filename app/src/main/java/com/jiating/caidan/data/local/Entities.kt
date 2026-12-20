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
    /** 预制卡通头像标识，对应 [com.jiating.caidan.domain.MemberAvatarCatalog]，如 father_2。 */
    val avatarKey: String = "",
    val sortOrder: Int,
)

/**
 * 家人会做某道菜的关系表：有行=会做，无行=不会做。
 * 不存「不会做」记录。
 */
@Entity(
    tableName = "member_can_cook",
    primaryKeys = ["memberId", "dishId"],
    foreignKeys = [
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = DishEntity::class,
            parentColumns = ["id"],
            childColumns = ["dishId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("dishId"), Index("memberId")],
)
data class MemberCanCookEntity(
    val memberId: Long,
    val dishId: Long,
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
    val liquidGlassDynamics: Boolean = true,
)
