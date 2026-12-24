package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.usecase.ProductName

/** Operações de produto usadas pelas compras e pelo estoque. Chamar dentro de uma transação. */

internal fun Database.productUnit(id: Long): ProductUnit? =
    query("SELECT unit FROM products WHERE id = ?", id) { ProductUnit.fromSymbol(it.text("unit")) }.firstOrNull()

internal fun Database.productIdByName(name: String): Long? =
    query("SELECT id FROM products WHERE name_key = ?", ProductName.key(name)) { it.long("id") }.firstOrNull()

internal fun SQLiteDatabase.insertProduct(product: Product): Long =
    insertOrThrow("products", null, product.values())

internal fun Product.values() = ContentValues().also {
    it.put("name", ProductName.clean(name))
    it.put("name_key", ProductName.key(name))
    it.put("unit", unit.symbol)
    it.put("cost_cents", costCents)
    it.put("price_cents", priceCents)
    it.put("min_stock", minStock)
}

/** Custo = o da compra mais recente. Sem nenhuma compra, mantém o que estava. */
internal fun SQLiteDatabase.refreshCost(productId: Long) {
    execSQL(
        """UPDATE products SET cost_cents = COALESCE((
                SELECT i.unit_cost_cents FROM items i JOIN purchases p ON p.id = i.purchase_id
                WHERE i.product_id = products.id ORDER BY p.date DESC, p.id DESC, i.id DESC LIMIT 1
            ), cost_cents) WHERE id = ?""",
        arrayOf<Any>(productId),
    )
}
