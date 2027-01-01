package com.noctura.keuangan.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER_TO_SAVINGS,
    TRANSFER_FROM_SAVINGS,
    GOAL_COMPLETED
}

enum class MoneySource {
    MAIN,
    SAVINGS
}

enum class SavingsPeriod {
    DAILY,
    WEEKLY,
    MONTHLY
}

enum class SavingsStatus {
    ACTIVE,
    COMPLETED
}

enum class CategoryKind {
    INCOME,
    EXPENSE
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val color: Long,
    val kind: CategoryKind
)

@Entity(tableName = "savings")
data class SavingsEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val target: Long,
    val period: SavingsPeriod,
    val amountPerPeriod: Long,
    val status: SavingsStatus = SavingsStatus.ACTIVE,
    val deletedAt: Long? = null
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = SavingsEntity::class,
            parentColumns = ["id"],
            childColumns = ["savingsId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("rootId"),
        Index("categoryId"),
        Index("savingsId"),
        Index("occurredAt")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val rootId: Long = 0,
    val revision: Int = 0,
    val type: TransactionType,
    val amount: Long,
    val name: String,
    val note: String = "",
    val categoryId: Long?,
    val source: MoneySource,
    val savingsId: Long? = null,
    val occurredAt: Long,
    val createdAt: Long
)
