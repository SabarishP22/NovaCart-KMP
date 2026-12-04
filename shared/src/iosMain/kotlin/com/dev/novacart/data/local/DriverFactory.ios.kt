package com.dev.novacart.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import org.koin.core.module.Module
import org.koin.dsl.module

/** Koin module with the native SQLite driver; SQLDelight runs schema migrations on open. */
fun iosPlatformModule(): Module = module {
    single<SqlDriver> {
        NativeSqliteDriver(NovaDatabase.Schema, "novacart.db")
    }
}
