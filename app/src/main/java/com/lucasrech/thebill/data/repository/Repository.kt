package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import android.database.Cursor
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Installment
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.PurchaseItem
import java.time.LocalDate
import java.time.YearMonth

class Repository(private val database: Database) {
    fun cards(): List<Card> = query("SELECT * FROM cards ORDER BY nickname COLLATE NOCASE") {
        Card(it.long("id"), it.text("nickname"), it.int("closing_day"), it.int("due_day"), it.long("limit_cents"))
    }

    fun saveCard(card: Card) {
        val values = ContentValues().apply {
            put("nickname", card.nickname)
            put("closing_day", card.closingDay)
            put("due_day", card.dueDay)
            put("limit_cents", card.limitCents)
        }
        val db = database.writableDatabase
        if (card.id == 0L) db.insertOrThrow("cards", null, values)
        else db.update("cards", values, "id = ?", arrayOf(card.id.toString()))
    }

    /** Retorna false se o cartão tem compras e por isso não pode ser excluído. */
    fun deleteCard(id: Long): Boolean {
        val used = query("SELECT 1 FROM purchases WHERE card_id = ? LIMIT 1", id) { true }.isNotEmpty()
        if (!used) database.writableDatabase.delete("cards", "id = ?", arrayOf(id.toString()))
        return !used
    }

    fun purchases(): List<Purchase> {
        val items = query("SELECT * FROM items ORDER BY id") {
            it.long("purchase_id") to PurchaseItem(it.text("name"), it.int("quantity"), it.long("unit_cost_cents"))
        }.groupBy({ it.first }, { it.second })
        val installments = query("SELECT * FROM installments ORDER BY number") {
            it.long("purchase_id") to Installment(
                it.int("number"),
                YearMonth.parse(it.text("invoice")),
                LocalDate.ofEpochDay(it.long("due_date")),
                it.long("amount_cents"),
            )
        }.groupBy({ it.first }, { it.second })
        return query("SELECT * FROM purchases ORDER BY date DESC, id DESC") {
            val id = it.long("id")
            Purchase(
                id = id,
                cardId = it.long("card_id"),
                date = LocalDate.ofEpochDay(it.long("date")),
                supplier = it.text("supplier"),
                totalCents = it.long("total_cents"),
                items = items[id].orEmpty(),
                installments = installments[id].orEmpty(),
            )
        }
    }

    fun addPurchase(purchase: Purchase) {
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            val id = db.insertOrThrow("purchases", null, ContentValues().apply {
                put("card_id", purchase.cardId)
                put("date", purchase.date.toEpochDay())
                put("supplier", purchase.supplier)
                put("total_cents", purchase.totalCents)
            })
            purchase.items.forEach { item ->
                db.insertOrThrow("items", null, ContentValues().apply {
                    put("purchase_id", id)
                    put("name", item.name)
                    put("quantity", item.quantity)
                    put("unit_cost_cents", item.unitCostCents)
                })
            }
            purchase.installments.forEach { part ->
                db.insertOrThrow("installments", null, ContentValues().apply {
                    put("purchase_id", id)
                    put("number", part.number)
                    put("invoice", part.invoice.toString())
                    put("due_date", part.dueDate.toEpochDay())
                    put("amount_cents", part.amountCents)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deletePurchase(id: Long) {
        database.writableDatabase.delete("purchases", "id = ?", arrayOf(id.toString()))
    }

    private fun <T> query(sql: String, vararg args: Any, map: (Cursor) -> T): List<T> =
        database.readableDatabase.rawQuery(sql, args.map { it.toString() }.toTypedArray()).use { cursor ->
            buildList { while (cursor.moveToNext()) add(map(cursor)) }
        }

    private fun Cursor.long(column: String) = getLong(getColumnIndexOrThrow(column))
    private fun Cursor.int(column: String) = getInt(getColumnIndexOrThrow(column))
    private fun Cursor.text(column: String) = getString(getColumnIndexOrThrow(column))
}
