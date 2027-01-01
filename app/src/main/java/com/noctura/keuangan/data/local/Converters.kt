package com.noctura.keuangan.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromMoneySource(value: MoneySource): String = value.name

    @TypeConverter
    fun toMoneySource(value: String): MoneySource = MoneySource.valueOf(value)

    @TypeConverter
    fun fromSavingsPeriod(value: SavingsPeriod): String = value.name

    @TypeConverter
    fun toSavingsPeriod(value: String): SavingsPeriod = SavingsPeriod.valueOf(value)

    @TypeConverter
    fun fromSavingsStatus(value: SavingsStatus): String = value.name

    @TypeConverter
    fun toSavingsStatus(value: String): SavingsStatus = SavingsStatus.valueOf(value)

    @TypeConverter
    fun fromCategoryKind(value: CategoryKind): String = value.name

    @TypeConverter
    fun toCategoryKind(value: String): CategoryKind = CategoryKind.valueOf(value)
}
