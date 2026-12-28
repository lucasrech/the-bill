package com.lucasrech.thebill.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.lucasrech.thebill.domain.usecase.ProductBackfill
import java.time.LocalDate

/** Roda dentro da transação aberta pelo SQLiteOpenHelper: se falhar, nada muda. */
internal object Migrations {
    fun from1to2(db: SQLiteDatabase) {
        Schema.MIGRATE_1_2.forEach(db::execSQL)
        db.execSQL(Schema.INSERT_OPENING_DATE, arrayOf<Any>(LocalDate.now().toEpochDay()))
        linkItemsToProducts(db)
    }

    fun from2to3(db: SQLiteDatabase) {
        Schema.MIGRATE_2_3.forEach(db::execSQL)
    }

    private fun linkItemsToProducts(db: SQLiteDatabase) {
        val items = db.rawQuery(
            """SELECT i.id, i.purchase_id, p.date, i.name, i.unit_cost_cents
                FROM items i JOIN purchases p ON p.id = i.purchase_id""",
            null,
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        ProductBackfill.LegacyItem(
                            c.getLong(0), c.getLong(1), LocalDate.ofEpochDay(c.getLong(2)), c.getString(3), c.getLong(4),
                        ),
                    )
                }
            }
        }
        ProductBackfill.group(items).forEach { group ->
            val productId = db.insertOrThrow("products", null, ContentValues().apply {
                put("name", group.name)
                put("name_key", group.key)
                put("cost_cents", group.costCents)
            })
            val link = ContentValues().apply { put("product_id", productId) }
            group.itemIds.forEach { db.update("items", link, "id = ?", arrayOf(it.toString())) }
        }
    }
}
