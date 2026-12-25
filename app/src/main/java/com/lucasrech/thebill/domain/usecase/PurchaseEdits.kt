package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Installment
import com.lucasrech.thebill.domain.model.Purchase
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object PurchaseEdits {
    /** Ajuste manual da compra: meses entre a fatura calculada e a 1ª fatura gravada. */
    fun invoiceShift(card: Card, purchase: Purchase): Int {
        val first = purchase.installments.firstOrNull()?.invoice ?: return 0
        return ChronoUnit.MONTHS.between(InvoiceCalculator.firstInvoice(card, purchase.date), first).toInt()
    }

    /**
     * Parcelas de uma compra editada. Mantém as antigas (e seus vencimentos) se cartão, data, total,
     * número de parcelas e 1ª fatura não mudaram.
     */
    fun installments(
        old: Purchase,
        card: Card,
        date: LocalDate,
        totalCents: Long,
        count: Int,
        first: YearMonth,
    ): List<Installment> {
        val same = old.cardId == card.id && old.date == date && old.totalCents == totalCents &&
            old.installments.size == count && old.installments.firstOrNull()?.invoice == first
        return if (same) old.installments else InvoiceCalculator.installments(card, totalCents, count, first)
    }
}
