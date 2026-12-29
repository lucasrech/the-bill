package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.Installment
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.PurchaseItem
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.repository.PurchaseRepository
import com.lucasrech.thebill.domain.usecase.PaymentChange
import java.time.LocalDate
import java.time.YearMonth

class SqlitePurchaseRepository(private val database: Database) : PurchaseRepository {
    override fun purchases(): List<Purchase> {
        val items = database.query(
            """SELECT i.*, p.unit AS unit FROM items i LEFT JOIN products p ON p.id = i.product_id ORDER BY i.id""",
        ) {
            it.long("purchase_id") to PurchaseItem(
                name = it.text("name"),
                quantity = it.long("quantity"),
                unitCostCents = it.long("unit_cost_cents"),
                unit = ProductUnit.fromSymbol(it.textOrNull("unit").orEmpty()),
                productId = it.longOrNull("product_id"),
            )
        }.groupBy({ it.first }, { it.second })
        val installments = database.query("SELECT * FROM installments ORDER BY number") {
            it.long("purchase_id") to Installment(
                it.int("number"),
                YearMonth.parse(it.text("invoice")),
                LocalDate.ofEpochDay(it.long("due_date")),
                it.long("amount_cents"),
            )
        }.groupBy({ it.first }, { it.second })
        return database.query("SELECT * FROM purchases ORDER BY date DESC, id DESC") {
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

    override fun addPurchase(purchase: Purchase) {
        database.transaction { db ->
            ensureOtherPayment(db, purchase.cardId)
            val id = db.insertOrThrow("purchases", null, purchase.values())
            insertParts(db, id, purchase).forEach(db::refreshCost)
        }
    }

    override fun updatePurchase(purchase: Purchase, paymentChanges: List<PaymentChange>) {
        database.transaction { db ->
            ensureOtherPayment(db, purchase.cardId)
            val args = arrayOf(purchase.id.toString())
            require(db.update("purchases", purchase.values(), "id = ?", args) == 1) { "Compra não encontrada" }
            val before = productIds(purchase.id)
            db.delete("items", "purchase_id = ?", args)
            db.delete("installments", "purchase_id = ?", args)
            val after = insertParts(db, purchase.id, purchase)
            (before + after).forEach(db::refreshCost)
            apply(db, paymentChanges)
        }
    }

    override fun deletePurchase(id: Long, paymentChanges: List<PaymentChange>) {
        database.transaction { db ->
            val products = productIds(id)
            db.delete("purchases", "id = ?", arrayOf(id.toString()))
            products.forEach(db::refreshCost)
            apply(db, paymentChanges)
        }
    }

    /**
     * A compra fora do cartão aponta para um "cartão" reservado, que não aparece em tela nenhuma.
     * Assim o banco não precisa mudar de estrutura.
     */
    private fun ensureOtherPayment(db: SQLiteDatabase, cardId: Long) {
        if (cardId != OTHER_PAYMENT_ID) return
        db.execSQL(
            "INSERT OR IGNORE INTO cards(id, nickname, closing_day, due_day, limit_cents) VALUES(-1, 'Outros', 1, 1, 0)",
        )
    }

    private fun apply(db: SQLiteDatabase, changes: List<PaymentChange>) {
        changes.forEach { change ->
            val args = arrayOf(change.paymentId.toString())
            if (change.newAmountCents <= 0) {
                db.delete("invoice_payment_entries", "id = ?", args)
            } else {
                val values = ContentValues().apply { put("amount_cents", change.newAmountCents) }
                db.update("invoice_payment_entries", values, "id = ?", args)
            }
        }
    }

    private fun productIds(purchaseId: Long): Set<Long> = database.query(
        "SELECT product_id FROM items WHERE purchase_id = ? AND product_id IS NOT NULL",
        purchaseId,
    ) { it.long("product_id") }.toSet()

    private fun Purchase.values() = ContentValues().also {
        it.put("card_id", cardId)
        it.put("date", date.toEpochDay())
        it.put("supplier", supplier)
        it.put("total_cents", totalCents)
    }

    /** Grava itens e parcelas; retorna os produtos usados. */
    private fun insertParts(db: SQLiteDatabase, purchaseId: Long, purchase: Purchase): Set<Long> {
        val products = purchase.items.map { item ->
            val productId = productFor(db, item)
            db.insertOrThrow("items", null, ContentValues().apply {
                put("purchase_id", purchaseId)
                put("product_id", productId)
                put("name", item.name)
                put("quantity", item.quantity)
                put("unit_cost_cents", item.unitCostCents)
            })
            productId
        }.toSet()
        purchase.installments.forEach { part ->
            db.insertOrThrow("installments", null, ContentValues().apply {
                put("purchase_id", purchaseId)
                put("number", part.number)
                put("invoice", part.invoice.toString())
                put("due_date", part.dueDate.toEpochDay())
                put("amount_cents", part.amountCents)
            })
        }
        return products
    }

    private fun productFor(db: SQLiteDatabase, item: PurchaseItem): Long {
        val existing = item.productId?.takeIf { database.productUnit(it) != null }
            ?: database.productIdByName(item.name)
        val unit = existing?.let(database::productUnit) ?: item.unit
        require(Quantity.isValid(item.quantity, unit)) { "${item.name}: a quantidade deve ser inteira" }
        return existing ?: db.insertProduct(
            Product(name = item.name, costCents = item.unitCostCents, priceCents = 0, unit = item.unit),
        )
    }
}
