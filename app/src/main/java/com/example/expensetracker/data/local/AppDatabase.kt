package com.example.expensetracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.expensetracker.data.local.converter.Converters
import com.example.expensetracker.data.local.dao.BudgetDao
import com.example.expensetracker.data.local.dao.ExpenseDao
import com.example.expensetracker.data.local.dao.PendingTransactionDao
import com.example.expensetracker.data.local.entity.BudgetEntity
import com.example.expensetracker.data.local.entity.ExpenseEntity
import com.example.expensetracker.data.local.entity.PendingTransactionEntity

/**
 * Main Room Database configuration class.
 * It contains the database schema (entities), type converters, and exposes the DAOs.
 * It remains clean and agnostic of the SQLCipher encryption passphrase, which is supplied
 * dynamically at runtime during build setup.
 */

@Database(entities = [ExpenseEntity::class, BudgetEntity::class, PendingTransactionEntity::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao

    abstract fun budgetDao(): BudgetDao

    abstract fun pendingTransactionDao(): PendingTransactionDao

    companion object {
        const val DATABASE_NAME = "expense_tracker_secure.db"
    }
}
