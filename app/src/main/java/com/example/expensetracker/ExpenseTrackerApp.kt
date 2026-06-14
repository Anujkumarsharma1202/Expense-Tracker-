package com.example.expensetracker

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Base Application class for the app.
 * Annotated with @HiltAndroidApp to trigger Dagger-Hilt's compile-time code generation
 * and establish the application-level dependency container.
 */
@HiltAndroidApp
class ExpenseTrackerApp : Application()
