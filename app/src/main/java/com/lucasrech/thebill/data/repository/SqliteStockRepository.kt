package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.model.StockLevel
import com.lucasrech.thebill.domain.repository.StockRepository
import com.lucasrech.thebill.domain.usecase.ProductName
import java.time.LocalDate

class SqliteStockRepository(private val database: Database) : StockRepository {
    /** O estoque não é gravado: compras - vendas + ajustes. */
    override fun levels(): List<StockLevel> = database.query(
        """SELECT p.*,
            COALESCE((SELECT SUM(quantity) FROM items WHERE product_id = p.id), 0)
            - COALESCE((SELECT SUM(quantity) FROM sale_items WHERE product_id = p.id), 0)
            + COALESCE((SELECT SUM(delta) FROM stock_adjustments WHERE product_id = p.id), 0) AS stock
            FROM products p ORDER BY p.name_key""",
    ) {
        StockLevel(
            Product(
                id = it.long("id"),
                name = it.text("name"),
                costCents = it.long("cost_cents"),
                priceCents = it.long("price_cents"),
                minStock = it.long("min_stock"),
                unit = ProductUnit.fromSymbol(it.text("unit")),
            ),
            it.long("stock"),
        )
    }

    override fun saveProduct(product: Product): Long = database.transaction { db ->
        require(ProductName.key(product.name).isNotEmpty()) { "Informe o nome do produto" }
        val sameName = database.productIdByName(product.name)
        require(sameName == null || sameName == product.id) { "Já existe um produto com este nome" }
        if (product.id == 0L) {
            db.insertProduct(product)
        } else {
            require(product.unit.allowsFraction || !hasFraction(product.id)) {
                "Este produto tem quantidades fracionadas; não pode ser em unidades"
            }
            db.update("products", product.values(), "id = ?", arrayOf(product.id.toString()))
            product.id
        }
    }

    override fun adjust(productId: Long, delta: Long, date: LocalDate, reason: String) {
        database.transaction { db ->
            val unit = requireNotNull(database.productUnit(productId)) { "Produto não encontrado" }
            require(Quantity.isValid(delta, unit)) { "A quantidade deve ser inteira" }
            db.insertOrThrow("stock_adjustments", null, ContentValues().apply {
                put("product_id", productId)
                put("date", date.toEpochDay())
                put("delta", delta)
                put("reason", reason)
            })
        }
    }

    override fun merge(fromId: Long, intoId: Long) {
        if (fromId == intoId) return
        database.transaction { db ->
            val from = requireNotNull(database.productUnit(fromId)) { "Produto não encontrado" }
            val into = requireNotNull(database.productUnit(intoId)) { "Produto não encontrado" }
            require(from == into) { "Os produtos têm unidades diferentes" }
            val values = ContentValues().apply { put("product_id", intoId) }
            listOf("items", "sale_items", "stock_adjustments").forEach {
                db.update(it, values, "product_id = ?", arrayOf(fromId.toString()))
            }
            db.delete("products", "id = ?", arrayOf(fromId.toString()))
            db.refreshCost(intoId)
        }
    }

    override fun deleteProduct(id: Long): Boolean = database.transaction { db ->
        val used = database.query(
            """SELECT 1 WHERE EXISTS(SELECT 1 FROM items WHERE product_id = ?)
                OR EXISTS(SELECT 1 FROM sale_items WHERE product_id = ?)""",
            id, id,
        ) { true }.isNotEmpty()
        if (!used) db.delete("products", "id = ?", arrayOf(id.toString()))
        !used
    }

    private fun hasFraction(id: Long): Boolean = database.query(
        """SELECT 1 FROM (
            SELECT quantity AS q FROM items WHERE product_id = ?
            UNION ALL SELECT quantity FROM sale_items WHERE product_id = ?
            UNION ALL SELECT delta FROM stock_adjustments WHERE product_id = ?
        ) WHERE q % 1000 != 0 LIMIT 1""",
        id, id, id,
    ) { true }.isNotEmpty()
}
