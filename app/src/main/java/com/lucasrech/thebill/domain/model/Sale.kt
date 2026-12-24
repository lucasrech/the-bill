package com.lucasrech.thebill.domain.model

import java.time.LocalDate

enum class PaymentMethod { CASH, PIX, DEBIT, CREDIT, STORE_CREDIT }

/** [quantity] em milésimos. */
data class SaleItem(
    val productId: Long,
    val name: String,
    val quantity: Long,
    val unitPriceCents: Long,
    val unitCostCents: Long,
    val unit: ProductUnit = ProductUnit.UN,
) {
    val totalCents: Long get() = Quantity.total(quantity, unitPriceCents)
}

/**
 * [receivedDate] é o dia em que o dinheiro entra. Dinheiro, Pix, débito e crédito já nascem preenchidos
 * (no crédito, com data futura); no fiado fica nulo até marcar como recebido.
 */
data class Receivable(
    val saleId: Long,
    val number: Int,
    val dueDate: LocalDate,
    val amountCents: Long,
    val receivedDate: LocalDate?,
)

data class Sale(
    val id: Long = 0,
    val date: LocalDate,
    val method: PaymentMethod,
    val customer: String,
    val totalCents: Long,
    val items: List<SaleItem>,
    val receivables: List<Receivable>,
)
