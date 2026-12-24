package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.Settings
import com.lucasrech.thebill.domain.repository.SettingsRepository
import java.time.LocalDate

class SqliteSettingsRepository(private val database: Database) : SettingsRepository {
    override fun settings(): Settings {
        val values = database.query("SELECT * FROM settings") { it.text("key") to it.long("value") }.toMap()
        return Settings(
            openingBalanceCents = values["opening_balance_cents"] ?: 0,
            openingDate = values["opening_balance_date"]?.let(LocalDate::ofEpochDay) ?: LocalDate.now(),
            alertDays = values["alert_days"]?.toInt() ?: 3,
        )
    }

    override fun save(settings: Settings) {
        database.transaction { db ->
            mapOf(
                "opening_balance_cents" to settings.openingBalanceCents,
                "opening_balance_date" to settings.openingDate.toEpochDay(),
                "alert_days" to settings.alertDays.toLong(),
            ).forEach { (key, value) ->
                db.insertWithOnConflict("settings", null, ContentValues().apply {
                    put("key", key)
                    put("value", value)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
    }
}
