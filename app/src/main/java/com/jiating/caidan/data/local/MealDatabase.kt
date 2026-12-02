package com.jiating.caidan.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DishEntity::class,
        IngredientEntity::class,
        MealEntryEntity::class,
        MemberEntity::class,
        ShoppingItemEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MealDatabase : RoomDatabase() {
    abstract fun dishDao(): DishDao
    abstract fun mealDao(): MealDao
    abstract fun memberDao(): MemberDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var instance: MealDatabase? = null

        fun create(context: Context): MealDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MealDatabase::class.java,
                    "jiating_caidan.db",
                ).build().also { instance = it }
            }
        }
    }
}
