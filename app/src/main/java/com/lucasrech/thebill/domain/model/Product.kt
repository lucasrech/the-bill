package com.lucasrech.thebill.domain.model

/** [priceCents] 0 = sem preço. [minStock] em milésimos; 0 = sem alerta. */
data class Product(
    val id: Long = 0,
    val name: String,
    val costCents: Long,
    val priceCents: Long,
    val minStock: Long = DEFAULT_MIN_STOCK,
    val unit: ProductUnit = ProductUnit.UN,
) {
    companion object {
        const val DEFAULT_MIN_STOCK = 5 * Quantity.SCALE
    }
}

/** [quantity] em milésimos; pode ser negativa (venda sem estoque). */
data class StockLevel(val product: Product, val quantity: Long) {
    val low: Boolean get() = product.minStock > 0 && quantity <= product.minStock
}
