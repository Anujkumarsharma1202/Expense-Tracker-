package com.example.expensetracker.di

import android.content.Context
import androidx.room.Room
import com.example.expensetracker.data.local.AppDatabase
import com.example.expensetracker.data.local.dao.BudgetDao
import com.example.expensetracker.data.local.dao.ExpenseDao
import com.example.expensetracker.data.local.dao.PendingTransactionDao
import com.example.expensetracker.data.repository.BudgetRepositoryImpl
import com.example.expensetracker.data.repository.ExpenseRepositoryImpl
import com.example.expensetracker.data.repository.PendingTransactionRepositoryImpl
import com.example.expensetracker.domain.repository.BudgetRepository
import com.example.expensetracker.domain.repository.ExpenseRepository
import com.example.expensetracker.domain.repository.PendingTransactionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

/**
 * Dagger-Hilt dependency injection module.
 * Provides singleton instances of our Database, DAOs, and binds repository interfaces.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    /**
     * Binds the interface ExpenseRepository to its implementation ExpenseRepositoryImpl.
     */
    @Binds
    @Singleton
    abstract fun bindExpenseRepository(
        impl: ExpenseRepositoryImpl
    ): ExpenseRepository

    /**
     * Binds the interface BudgetRepository to its implementation BudgetRepositoryImpl.
     */
    @Binds
    @Singleton
    abstract fun bindBudgetRepository(
        impl: BudgetRepositoryImpl
    ): BudgetRepository

    /**
     * Binds the interface PendingTransactionRepository to its implementation PendingTransactionRepositoryImpl.
     */
    @Binds
    @Singleton
    abstract fun bindPendingTransactionRepository(
        impl: PendingTransactionRepositoryImpl
    ): PendingTransactionRepository

    companion object {

        @Provides
        @Singleton
        fun provideAppDatabase(
            @ApplicationContext context: Context
        ): AppDatabase {
            // 1. Initialize SQLCipher's native binary drivers.
            System.loadLibrary("sqlcipher")

            // 2. Generate/Provide the encryption passphrase.
            // For now, we use a fixed testing passphrase. In Phase 5, we will secure this
            // by using the Android Keystore system to securely store and fetch it.
            val passphrase = "secure_passphrase_for_testing".toByteArray()
            val factory = SupportOpenHelperFactory(passphrase)

            // 3. Build Room Database with the custom SQLCipher openHelperFactory.
            return Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                AppDatabase.DATABASE_NAME
            )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration() // Reset schema in case of changes during prototyping
            .build()
        }

        @Provides
        fun provideExpenseDao(database: AppDatabase): ExpenseDao {
            return database.expenseDao()
        }

        @Provides
        fun provideBudgetDao(database: AppDatabase): BudgetDao {
            return database.budgetDao()
        }

        @Provides
        fun providePendingTransactionDao(database: AppDatabase): PendingTransactionDao {
            return database.pendingTransactionDao()
        }
    }
}
