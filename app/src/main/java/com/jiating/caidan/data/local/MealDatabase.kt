package com.jiating.caidan.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DishEntity::class,
        IngredientEntity::class,
        MealEntryEntity::class,
        MemberEntity::class,
        ShoppingItemEntity::class,
        SettingsEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class MealDatabase : RoomDatabase() {
    abstract fun dishDao(): DishDao
    abstract fun mealDao(): MealDao
    abstract fun memberDao(): MemberDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE shopping_items ADD COLUMN alsoToTaste INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        @Volatile
        private var instance: MealDatabase? = null

        fun create(context: Context): MealDatabase {
            return instance ?: synchronized(this) {
                instance ?:                 Room.databaseBuilder(
                    context.applicationContext,
                    MealDatabase::class.java,
                    "jiating_caidan.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
        }
    }
}
