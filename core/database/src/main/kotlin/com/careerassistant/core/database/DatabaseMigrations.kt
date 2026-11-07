package com.careerassistant.core.database

import androidx.room.migration.Migration

/**
 * Hand-written migrations, registered on the database builder in order.
 *
 * Room generates the additive migrations so far (see `autoMigrations` on [CareerDatabase]),
 * so the list is empty. A hand-written one looks like:
 * ```
 * val MIGRATION_2_3 = object : Migration(2, 3) {
 *     override fun migrate(db: SupportSQLiteDatabase) {
 *         db.execSQL("ALTER TABLE job_applications ADD COLUMN salary TEXT")
 *     }
 * }
 * ```
 * The app never falls back to a destructive migration: losing a user's applications
 * and CVs on update is worse than a crash caught in testing.
 */
object DatabaseMigrations {
    val ALL: Array<Migration> = emptyArray()
}
