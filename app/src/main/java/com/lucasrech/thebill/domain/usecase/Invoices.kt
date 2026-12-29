package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.domain.model.Purchase

object Invoices {
    /**
     * Uma fatura por cartão e mês, ordenadas por vencimento. Se os dias do cartão mudaram e há parcelas
     * com vencimentos diferentes no mesmo mês, vale o mais cedo.
     */
    fun build(purchases: List<Purchase>, payments: List<InvoicePayment>): List<Invoice> {
        val paid = payments.groupBy { it.cardId to it.invoice }
            .mapValues { entry -> entry.value.sumOf { it.amountCents } }
        return purchases
            .filter { it.cardId != OTHER_PAYMENT_ID }
            .flatMap { purchase -> purchase.installments.map { purchase.cardId to it } }
            .groupBy({ it.first to it.second.invoice }, { it.second })
            .map { (key, parts) ->
                Invoice(
                    cardId = key.first,
                    month = key.second,
                    dueDate = parts.minOf { it.dueDate },
                    totalCents = parts.sumOf { it.amountCents },
                    paidCents = paid[key] ?: 0,
                )
            }
            .sortedWith(compareBy({ it.dueDate }, { it.cardId }))
    }

    /** Limite menos tudo que falta pagar, inclusive parcelas futuras. Pode ser negativo. */
    fun availableLimit(card: Card, invoices: List<Invoice>): Long =
        card.limitCents - invoices.filter { it.cardId == card.id }.sumOf { it.openCents }
}
