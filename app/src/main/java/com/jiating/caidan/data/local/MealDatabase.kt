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
        MemberCanCookEntity::class,
        FridgeItemEntity::class,
        SettingsEntity::class,
    ],
    version = 12,
    exportSchema = false,
)
abstract class MealDatabase : RoomDatabase() {
    abstract fun dishDao(): DishDao
    abstract fun mealDao(): MealDao
    abstract fun memberDao(): MemberDao
    abstract fun memberCanCookDao(): MemberCanCookDao
    abstract fun fridgeDao(): FridgeDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE shopping_items ADD COLUMN alsoToTaste INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS fridge_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        amount REAL,
                        unit TEXT NOT NULL,
                        expiresOnEpochDay INTEGER
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_fridge_items_name ON fridge_items(name)",
                )
                db.execSQL(
                    "ALTER TABLE settings ADD COLUMN mealRemindersEnabled INTEGER NOT NULL DEFAULT 1",
                )
                db.execSQL(
                    "ALTER TABLE settings ADD COLUMN breakfastReminderEnabled INTEGER NOT NULL DEFAULT 1",
                )
                db.execSQL(
                    "ALTER TABLE settings ADD COLUMN lunchReminderEnabled INTEGER NOT NULL DEFAULT 1",
                )
                db.execSQL(
                    "ALTER TABLE settings ADD COLUMN dinnerReminderEnabled INTEGER NOT NULL DEFAULT 1",
                )
                db.execSQL(
                    "ALTER TABLE dishes ADD COLUMN status TEXT NOT NULL DEFAULT '会做'",
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE dishes ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dishes ADD COLUMN videoUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS shopping_items")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 旧「想学」统一成「不会做」；空白回落到「会做」。
                db.execSQL("UPDATE dishes SET status = '不会做' WHERE status = '想学'")
                db.execSQL("UPDATE dishes SET status = '会做' WHERE trim(status) = ''")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 全局状态文案改为「已掌握 / 未掌握」；若曾误建家人关联表则删除。
                db.execSQL("UPDATE dishes SET status = '已掌握' WHERE status IN ('会做', '已掌握')")
                db.execSQL(
                    "UPDATE dishes SET status = '未掌握' WHERE status IN ('不会做', '想学', '已尝试') OR trim(status) = ''",
                )
                db.execSQL("DROP TABLE IF EXISTS member_dish_skills")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE fridge_items ADD COLUMN category TEXT NOT NULL DEFAULT ''",
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE fridge_items ADD COLUMN nameKey TEXT NOT NULL DEFAULT ''",
                )
                db.execSQL("UPDATE fridge_items SET name = trim(name)")
                db.execSQL("UPDATE fridge_items SET nameKey = lower(trim(name))")
                // 去掉仅大小写/空格不同的重复行，保留最小 id
                db.execSQL(
                    """
                    DELETE FROM fridge_items
                    WHERE id NOT IN (
                        SELECT MIN(id) FROM fridge_items GROUP BY nameKey
                    )
                    """.trimIndent(),
                )
                db.execSQL("DROP INDEX IF EXISTS index_fridge_items_name")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_fridge_items_nameKey ON fridge_items(nameKey)",
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS member_can_cook (
                        memberId INTEGER NOT NULL,
                        dishId INTEGER NOT NULL,
                        PRIMARY KEY(memberId, dishId),
                        FOREIGN KEY(memberId) REFERENCES members(id) ON DELETE CASCADE,
                        FOREIGN KEY(dishId) REFERENCES dishes(id) ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_member_can_cook_dishId ON member_can_cook(dishId)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_member_can_cook_memberId ON member_can_cook(memberId)",
                )
                // 旧全局「已掌握/会做」展开为：每位家人都会做该菜
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO member_can_cook (memberId, dishId)
                    SELECT m.id, d.id FROM members AS m
                    CROSS JOIN dishes AS d
                    WHERE d.status IN ('已掌握', '会做')
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE members ADD COLUMN avatarKey TEXT NOT NULL DEFAULT ''",
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE settings ADD COLUMN liquidGlassDynamics INTEGER NOT NULL DEFAULT 1",
                )
            }
        }

        @Volatile
        private var instance: MealDatabase? = null

        fun create(context: Context): MealDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MealDatabase::class.java,
                    "jiating_caidan.db",
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                ).build().also { instance = it }
            }
        }
    }
}
