package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Installment
import java.time.LocalDate
import java.time.YearMonth

object InvoiceCalculator {
    const val MAX_INSTALLMENTS = 48

    /** Em meses curtos, dias 29 a 31 viram o último dia do mês. */
    private fun dayIn(month: YearMonth, day: Int): LocalDate =
        month.atDay(minOf(day, month.lengthOfMonth()))

    /** Fatura (mês de vencimento) da primeira parcela. No dia do fechamento já vai para a seguinte. */
    fun firstInvoice(card: Card, purchaseDate: LocalDate): YearMonth {
        var closing = YearMonth.from(purchaseDate)
        if (!purchaseDate.isBefore(dayIn(closing, card.closingDay))) closing = closing.plusMonths(1)
        return if (card.dueDay > card.closingDay) closing else closing.plusMonths(1)
    }

    /** Divide o total; os centavos que sobram entram nas primeiras parcelas. */
    fun split(totalCents: Long, count: Int): List<Long> {
        require(totalCents > 0) { "Total deve ser positivo" }
        require(count in 1..MAX_INSTALLMENTS) { "Número de parcelas inválido" }
        val base = totalCents / count
        val remainder = totalCents % count
        return List(count) { base + if (it < remainder) 1 else 0 }
    }

    fun installments(card: Card, totalCents: Long, count: Int, first: YearMonth): List<Installment> =
        split(totalCents, count).mapIndexed { index, amount ->
            val invoice = first.plusMonths(index.toLong())
            Installment(index + 1, invoice, dayIn(invoice, card.dueDay), amount)
        }
}
