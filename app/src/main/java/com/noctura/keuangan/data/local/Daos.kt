package com.noctura.keuangan.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY kind ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE kind = :kind ORDER BY name ASC")
    fun observeByKind(kind: CategoryKind): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY kind ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE kind = :kind AND LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByNameAndKind(name: String, kind: CategoryKind): CategoryEntity?

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings WHERE deletedAt IS NULL ORDER BY status ASC, id DESC")
    fun observeNotDeleted(): Flow<List<SavingsEntity>>

    @Query("SELECT * FROM savings WHERE deletedAt IS NULL AND status = 'ACTIVE' ORDER BY id DESC")
    fun observeActive(): Flow<List<SavingsEntity>>

    @Query("SELECT * FROM savings ORDER BY id DESC")
    fun observeAllIncludingDeleted(): Flow<List<SavingsEntity>>

    @Query("SELECT * FROM savings")
    suspend fun getAll(): List<SavingsEntity>

    @Query("SELECT * FROM savings WHERE deletedAt IS NULL AND status = 'ACTIVE' ORDER BY id DESC")
    suspend fun getActive(): List<SavingsEntity>

    @Query("SELECT * FROM savings WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavingsEntity?

    @Query("SELECT * FROM savings WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<SavingsEntity?>

    @Insert
    suspend fun insert(savings: SavingsEntity): Long

    @Update
    suspend fun update(savings: SavingsEntity)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC, revision DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE rootId = :rootId ORDER BY revision DESC")
    suspend fun getRevisionsByRootId(rootId: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE rootId = :rootId ORDER BY revision DESC")
    fun observeRevisionsByRootId(rootId: Long): Flow<List<TransactionEntity>>

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Query("UPDATE transactions SET rootId = :rootId WHERE id = :id")
    suspend fun updateRootId(id: Long, rootId: Long)
}
