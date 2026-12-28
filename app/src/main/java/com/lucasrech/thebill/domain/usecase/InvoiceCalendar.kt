package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Invoice
import java.time.LocalDate
import java.time.YearMonth

/** Faturas organizadas pelo vencimento. */
object InvoiceCalendar {
    /** Semanas começando no domingo; nulo é um espaço vazio. */
    fun grid(month: YearMonth): List<List<LocalDate?>> {
        val blanks = month.atDay(1).dayOfWeek.value % 7
        val days = List<LocalDate?>(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
        return days.chunked(7).map { week -> week + List(7 - week.size) { null } }
    }

    fun byDay(invoices: List<Invoice>, month: YearMonth): Map<LocalDate, List<Invoice>> =
        invoices.filter { YearMonth.from(it.dueDate) == month }
            .sortedWith(compareBy({ it.dueDate }, { it.cardId }))
            .groupBy { it.dueDate }

    fun year(invoices: List<Invoice>, year: Int): List<Pair<YearMonth, List<Invoice>>> =
        (1..12).map { number ->
            val month = YearMonth.of(year, number)
            month to byDay(invoices, month).values.flatten()
        }

    /** Valor curto para caber no dia: "850", "1,2 mil", "15 mil". */
    fun shortValue(cents: Long): String {
        val reais = cents / 100
        return when {
            reais < 1_000 -> reais.toString()
            reais < 10_000 -> {
                val tenths = reais / 100
                val decimal = if (tenths % 10 == 0L) "" else ",${tenths % 10}"
                "${tenths / 10}$decimal mil"
            }
            reais < 1_000_000 -> "${reais / 1_000} mil"
            else -> "${reais / 1_000_000} mi"
        }
    }
}
