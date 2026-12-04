package com.dev.novacart.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.koin.core.module.Module
import org.koin.dsl.module

/** Koin module with the Android SQLite driver; SQLDelight runs schema migrations on open. */
fun androidPlatformModule(context: Context): Module = module {
    single<SqlDriver> {
        AndroidSqliteDriver(NovaDatabase.Schema, context.applicationContext, "novacart.db")
    }
}
