package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Invoice
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class CardSummary(
    val card: Card,
    val usedCents: Long,
    val availableCents: Long,
    /** Fatura em aberto com vencimento mais antigo (atrasada ou próxima). */
    val nextInvoice: Invoice?,
    val nextClosing: LocalDate,
    val daysToClosing: Long,
    /** Quando venceria uma compra feita hoje. */
    val buyingTodayDue: LocalDate,
)

/** Números do painel de cartões. */
object CardOverview {
    fun summaries(cards: List<Card>, invoices: List<Invoice>, today: LocalDate): List<CardSummary> =
        cards.map { card ->
            val open = invoices.filter { it.cardId == card.id && it.openCents > 0 }
            val closing = nextClosing(card, today)
            val first = InvoiceCalculator.firstInvoice(card, today)
            CardSummary(
                card = card,
                usedCents = open.sumOf { it.openCents },
                availableCents = Invoices.availableLimit(card, invoices),
                nextInvoice = open.minByOrNull { it.dueDate },
                nextClosing = closing,
                daysToClosing = ChronoUnit.DAYS.between(today, closing),
                buyingTodayDue = InvoiceCalculator.installments(card, 1, 1, first).first().dueDate,
            )
        }

    /** Próximo fechamento depois de hoje (no dia do fechamento, já vale o do mês seguinte). */
    fun nextClosing(card: Card, today: LocalDate): LocalDate {
        fun closingIn(month: YearMonth) = month.atDay(minOf(card.closingDay, month.lengthOfMonth()))
        val month = YearMonth.from(today)
        val thisMonth = closingIn(month)
        return if (today.isBefore(thisMonth)) thisMonth else closingIn(month.plusMonths(1))
    }

    /** Total em aberto por mês, a partir de [from]. */
    fun openByMonth(invoices: List<Invoice>, from: YearMonth, months: Int = 6): List<Pair<YearMonth, Long>> =
        List(months) { index ->
            val month = from.plusMonths(index.toLong())
            month to invoices.filter { it.month == month }.sumOf { it.openCents }
        }
}
