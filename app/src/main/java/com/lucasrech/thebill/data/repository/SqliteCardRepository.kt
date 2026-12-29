package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.repository.CardRepository

class SqliteCardRepository(private val database: Database) : CardRepository {
    override fun cards(): List<Card> = database.query("SELECT * FROM cards WHERE id > 0 ORDER BY nickname COLLATE NOCASE") {
        Card(it.long("id"), it.text("nickname"), it.int("closing_day"), it.int("due_day"), it.long("limit_cents"))
    }

    override fun saveCard(card: Card) {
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

    override fun deleteCard(id: Long) {
        database.transaction { db ->
            val args = arrayOf(id.toString())
            val products = database.query(
                """SELECT DISTINCT i.product_id FROM items i JOIN purchases p ON p.id = i.purchase_id
                    WHERE p.card_id = ? AND i.product_id IS NOT NULL""",
                id,
            ) { it.long("product_id") }
            // Itens e parcelas saem com a compra; os pagamentos, com o cartão (ON DELETE CASCADE).
            db.delete("purchases", "card_id = ?", args)
            db.delete("cards", "id = ?", args)
            products.forEach(db::refreshCost)
        }
    }
}
