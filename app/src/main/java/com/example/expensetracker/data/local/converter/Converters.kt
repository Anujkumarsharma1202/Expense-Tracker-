package com.example.expensetracker.data.local.converter

import androidx.room.TypeConverter
import com.example.expensetracker.domain.model.Category
import java.time.Instant

/**
 * Room Type Converters.
 * Since SQLite does not natively support non-primitive types like Instant or Enums,
 * we tell Room how to convert them back and forth between representations SQLite understands
 * (like Long and String).
 */
class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): Instant? {
        return value?.let { Instant.ofEpochMilli(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Instant?): Long? {
        return date?.toEpochMilli()
    }

    @TypeConverter
    fun fromCategory(value: String?): Category? {
        return value?.let { Category.valueOf(it) }
    }

    @TypeConverter
    fun categoryToString(category: Category?): String? {
        return category?.name
    }
}
