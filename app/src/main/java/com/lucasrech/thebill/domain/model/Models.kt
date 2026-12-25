package com.lucasrech.thebill.domain.model

import java.time.LocalDate
import java.time.YearMonth

data class Card(
    val id: Long = 0,
    val nickname: String,
    val closingDay: Int,
    val dueDay: Int,
    val limitCents: Long,
)

/** [quantity] em milésimos (ver [Quantity]). [productId] nulo: o repositório acha pelo nome ou cria o produto. */
data class PurchaseItem(
    val name: String,
    val quantity: Long,
    val unitCostCents: Long,
    /** Unidade usada quando o item cria um produto novo. */
    val unit: ProductUnit = ProductUnit.UN,
    val productId: Long? = null,
) {
    val totalCents: Long get() = Quantity.total(quantity, unitCostCents)
}

/** Parcela. A fatura é identificada pelo mês em que vence. */
data class Installment(
    val number: Int,
    val invoice: YearMonth,
    val dueDate: LocalDate,
    val amountCents: Long,
)

data class Purchase(
    val id: Long = 0,
    val cardId: Long,
    val date: LocalDate,
    val supplier: String,
    val totalCents: Long,
    val items: List<PurchaseItem>,
    val installments: List<Installment>,
)
