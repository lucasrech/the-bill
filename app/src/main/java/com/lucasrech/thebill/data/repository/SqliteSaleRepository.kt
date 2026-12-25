package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.model.Receivable
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.model.SaleItem
import com.lucasrech.thebill.domain.repository.SaleRepository
import java.time.LocalDate

class SqliteSaleRepository(private val database: Database) : SaleRepository {
    override fun sales(): List<Sale> {
        val items = database.query(
            """SELECT s.*, p.unit AS unit FROM sale_items s JOIN products p ON p.id = s.product_id ORDER BY s.id""",
        ) {
            it.long("sale_id") to SaleItem(
                productId = it.long("product_id"),
                name = it.text("name"),
                quantity = it.long("quantity"),
                unitPriceCents = it.long("unit_price_cents"),
                unitCostCents = it.long("unit_cost_cents"),
                unit = ProductUnit.fromSymbol(it.text("unit")),
            )
        }.groupBy({ it.first }, { it.second })
        val receivables = database.query("SELECT * FROM receivables ORDER BY number") {
            Receivable(
                saleId = it.long("sale_id"),
                number = it.int("number"),
                dueDate = LocalDate.ofEpochDay(it.long("due_date")),
                amountCents = it.long("amount_cents"),
                receivedDate = it.longOrNull("received_date")?.let(LocalDate::ofEpochDay),
            )
        }.groupBy { it.saleId }
        return database.query("SELECT * FROM sales ORDER BY date DESC, id DESC") {
            val id = it.long("id")
            Sale(
                id = id,
                date = LocalDate.ofEpochDay(it.long("date")),
                method = PaymentMethod.valueOf(it.text("method")),
                customer = it.text("customer"),
                totalCents = it.long("total_cents"),
                items = items[id].orEmpty(),
                receivables = receivables[id].orEmpty(),
            )
        }
    }

    override fun addSale(sale: Sale) {
        require(sale.method != PaymentMethod.STORE_CREDIT || sale.customer.isNotBlank()) {
            "Venda fiado precisa do nome do cliente"
        }
        database.transaction { db ->
            val id = db.insertOrThrow("sales", null, ContentValues().apply {
                put("date", sale.date.toEpochDay())
                put("method", sale.method.name)
                put("customer", sale.customer.trim())
                put("total_cents", sale.totalCents)
            })
            sale.items.forEach { item ->
                val unit = requireNotNull(database.productUnit(item.productId)) { "Produto não encontrado" }
                require(Quantity.isValid(item.quantity, unit)) { "${item.name}: a quantidade deve ser inteira" }
                db.insertOrThrow("sale_items", null, ContentValues().apply {
                    put("sale_id", id)
                    put("product_id", item.productId)
                    put("name", item.name)
                    put("quantity", item.quantity)
                    put("unit_price_cents", item.unitPriceCents)
                    put("unit_cost_cents", item.unitCostCents)
                })
            }
            sale.receivables.forEach { part ->
                db.insertOrThrow("receivables", null, ContentValues().apply {
                    put("sale_id", id)
                    put("number", part.number)
                    put("due_date", part.dueDate.toEpochDay())
                    put("amount_cents", part.amountCents)
                    put("received_date", part.receivedDate?.toEpochDay())
                })
            }
        }
    }

    override fun deleteSale(id: Long) {
        database.writableDatabase.delete("sales", "id = ?", arrayOf(id.toString()))
    }

    override fun setReceived(saleId: Long, number: Int, date: LocalDate?) {
        val values = ContentValues().apply { put("received_date", date?.toEpochDay()) }
        database.writableDatabase.update(
            "receivables", values, "sale_id = ? AND number = ?", arrayOf(saleId.toString(), number.toString()),
        )
    }
}
