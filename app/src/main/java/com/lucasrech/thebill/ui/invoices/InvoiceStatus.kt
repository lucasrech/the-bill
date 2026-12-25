package com.lucasrech.thebill.ui.invoices

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.usecase.InvoiceCalculator
import com.lucasrech.thebill.ui.common.Tone
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Texto e cor da situação de uma fatura. */
internal fun invoiceStatus(invoice: Invoice, card: Card?, today: LocalDate, alertDays: Int): Pair<String, Tone> {
    val days = ChronoUnit.DAYS.between(today, invoice.dueDate)
    return when {
        invoice.openCents == 0L -> "Paga" to Tone.OK
        days < 0 -> "Vencida" to Tone.DANGER
        days == 0L -> "Vence hoje" to Tone.WARNING
        days == 1L && days <= alertDays -> "Vence amanhã" to Tone.WARNING
        days <= alertDays -> "Vence em $days dias" to Tone.WARNING
        // Fechada: uma compra feita hoje já iria para uma fatura posterior.
        card != null && invoice.month < InvoiceCalculator.firstInvoice(card, today) -> "Fechada" to Tone.NEUTRAL
        else -> "Aberta" to Tone.NEUTRAL
    }
}
