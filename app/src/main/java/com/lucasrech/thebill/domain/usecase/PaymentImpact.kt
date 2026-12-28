package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.Purchase

/** Novo valor de um pagamento; zero apaga o registro. */
data class PaymentChange(val paymentId: Long, val newAmountCents: Long)

/** O que acontece com os pagamentos quando uma compra é excluída ou alterada. */
object PaymentImpact {
    /**
     * Ajustes para tirar dos pagamentos o valor que fica sem compra, começando pelo mais recente.
     * Vazio se nenhuma fatura paga diminui.
     */
    fun changes(before: List<Purchase>, after: List<Purchase>, payments: List<InvoicePayment>): List<PaymentChange> {
        val new = Invoices.build(after, emptyList()).associate { (it.cardId to it.month) to it.totalCents }
        return Invoices.build(before, emptyList()).flatMap { old ->
            val total = new[old.cardId to old.month] ?: 0
            val ofInvoice = payments.filter { it.cardId == old.cardId && it.invoice == old.month }
            // Só o que esta mudança deixou sem compra: crédito que já existia continua.
            var excess = minOf(ofInvoice.sumOf { it.amountCents } - total, old.totalCents - total)
            ofInvoice.sortedWith(compareByDescending<InvoicePayment> { it.paidDate }.thenByDescending { it.id })
                .mapNotNull { payment ->
                    if (excess <= 0) return@mapNotNull null
                    val removed = minOf(excess, payment.amountCents)
                    excess -= removed
                    PaymentChange(payment.id, payment.amountCents - removed)
                }
        }
    }

    fun removedCents(changes: List<PaymentChange>, payments: List<InvoicePayment>): Long {
        val amounts = payments.associate { it.id to it.amountCents }
        return changes.sumOf { (amounts[it.paymentId] ?: 0) - it.newAmountCents }
    }
}
