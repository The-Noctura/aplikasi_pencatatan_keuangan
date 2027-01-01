package com.noctura.keuangan.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        SavingsEntity::class,
        TransactionEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun savingsDao(): SavingsDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        private const val DB_NAME = "keuangan.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        val defaultCategories: List<CategoryEntity> = listOf(
            // High-contrast darker text colors on light/pastel backgrounds (design.md)
            CategoryEntity(name = "Gaji", color = 0xFF1B5E20, kind = CategoryKind.INCOME),
            CategoryEntity(name = "Bonus", color = 0xFF006064, kind = CategoryKind.INCOME),
            CategoryEntity(name = "Lainnya", color = 0xFF37474F, kind = CategoryKind.INCOME),
            CategoryEntity(name = "Makan & Minum", color = 0xFFBF360C, kind = CategoryKind.EXPENSE),
            CategoryEntity(name = "Transportasi", color = 0xFF1565C0, kind = CategoryKind.EXPENSE),
            CategoryEntity(name = "Belanja", color = 0xFF6A1B9A, kind = CategoryKind.EXPENSE),
            CategoryEntity(name = "Tagihan", color = 0xFFAD1457, kind = CategoryKind.EXPENSE),
            CategoryEntity(name = "Lainnya", color = 0xFF4E342E, kind = CategoryKind.EXPENSE)
        )

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            instance?.categoryDao()?.insertAll(defaultCategories)
                        }
                    }
                })
                .build()
        }
    }
}
