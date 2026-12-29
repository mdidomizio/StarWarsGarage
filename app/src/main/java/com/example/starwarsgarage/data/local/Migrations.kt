package com.example.starwarsgarage.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Versions 1 to 3 share the same `favorite_starships` table, so it is left alone. The catalog is
 * only a cache: it is recreated empty and filled by the next sync.
 */
val MIGRATIONS_TO_4: Array<Migration> = Array(3) { index ->
    object : Migration(index + 1, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `remote_keys`")
            db.execSQL("DROP TABLE IF EXISTS `starship_items`")
            db.execSQL(
                "CREATE TABLE `starship_items` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                    "`description` TEXT NOT NULL, `image` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
        }
    }
}
