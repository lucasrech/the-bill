package com.lucasrech.thebill.ui.purchases

import androidx.compose.runtime.saveable.listSaver
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.model.PurchaseItem
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.usecase.ProductName

/** Produto em digitação. [productId] só vale enquanto o nome for igual a [linkedName]. */
internal data class ItemDraft(
    val key: Int = 0,
    val name: String = "",
    val quantity: String = "1",
    val cost: String = "",
    val unit: ProductUnit = ProductUnit.UN,
    val productId: Long? = null,
    val linkedName: String = "",
) {
    fun linkedId(): Long? = productId?.takeIf { ProductName.key(name) == ProductName.key(linkedName) }

    /** Produto já cadastrado que o repositório vai usar para este item. */
    fun existing(products: List<Product>): Product? =
        linkedId()?.let { id -> products.firstOrNull { it.id == id } }
            ?: ProductName.key(name).let { key -> products.firstOrNull { ProductName.key(it.name) == key } }

    fun millis(unit: ProductUnit): Long? = Quantity.parse(quantity, unit)?.takeIf { it > 0 }

    fun toItem(products: List<Product>): PurchaseItem? {
        val effective = existing(products)?.unit ?: unit
        val amount = millis(effective) ?: return null
        val cents = Money.parse(cost) ?: return null
        if (name.isBlank()) return null
        return PurchaseItem(ProductName.clean(name), amount, cents, effective, linkedId())
    }

    fun fields(): List<String> =
        listOf(key.toString(), name, quantity, cost, unit.symbol, productId?.toString().orEmpty(), linkedName)

    companion object {
        private const val FIELDS = 7

        fun of(key: Int, item: PurchaseItem) = ItemDraft(
            key = key,
            name = item.name,
            quantity = Quantity.format(item.quantity),
            cost = Money.plain(item.unitCostCents),
            unit = item.unit,
            productId = item.productId,
            linkedName = item.name,
        )

        fun fromFields(v: List<String>) =
            ItemDraft(v[0].toInt(), v[1], v[2], v[3], ProductUnit.fromSymbol(v[4]), v[5].toLongOrNull(), v[6])

        val saver = listSaver<List<ItemDraft>, String>(
            save = { drafts -> drafts.flatMap { it.fields() } },
            restore = { values -> values.chunked(FIELDS).map(::fromFields) },
        )
    }
}
