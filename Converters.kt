package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.local.entity.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType {
        return try {
            TransactionType.valueOf(value)
        } catch (_: IllegalArgumentException) {
            TransactionType.CREDIT
        }
    }
}
