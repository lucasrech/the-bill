package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Expense
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.usecase.ExpenseSchedule
import com.lucasrech.thebill.domain.usecase.SaleSchedule
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleTest {
    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun dinheiroPixEDebitoEntramNoDia() {
        listOf(PaymentMethod.CASH, PaymentMethod.PIX, PaymentMethod.DEBIT).forEach {
            val part = SaleSchedule.receivables(it, day("2027-01-05"), 999, count = 3).single()
            assertEquals(day("2027-01-05"), part.receivedDate)
            assertEquals(999L, part.amountCents)
        }
    }

    @Test
    fun creditoUmMesPorParcelaComFimDeMes() {
        val parts = SaleSchedule.receivables(PaymentMethod.CREDIT, day("2027-01-31"), 1000, 3)
        assertEquals(listOf("2027-02-28", "2027-03-31", "2027-04-30"), parts.map { it.dueDate.toString() })
        assertEquals(listOf(334L, 333L, 333L), parts.map { it.amountCents })
        assertEquals(parts.map { it.dueDate }, parts.map { it.receivedDate })
    }

    @Test
    fun fiadoFicaAReceber() {
        val parts = SaleSchedule.receivables(
            PaymentMethod.STORE_CREDIT, day("2027-01-05"), 100, 2, day("2027-01-31"),
        )
        assertEquals(listOf("2027-01-31", "2027-02-28"), parts.map { it.dueDate.toString() })
        parts.forEach { assertNull(it.receivedDate) }
    }

    @Test
    fun despesaDia31EAnoBissexto() {
        val rent = Expense(1, "Aluguel", 100, day("2027-12-31"), true)
        assertEquals(
            listOf("2027-12-31", "2028-01-31", "2028-02-29"),
            ExpenseSchedule.occurrences(rent, YearMonth.of(2028, 2)).map { it.second.toString() },
        )
    }

    @Test
    fun despesaComFimEDespesaUnica() {
        val rent = Expense(1, "Aluguel", 100, day("2027-01-10"), true, YearMonth.of(2027, 2))
        assertEquals(2, ExpenseSchedule.occurrences(rent, YearMonth.of(2027, 12)).size)
        val once = Expense(2, "Luz", 100, day("2027-03-10"), false)
        assertEquals(1, ExpenseSchedule.occurrences(once, YearMonth.of(2027, 12)).size)
        assertEquals(0, ExpenseSchedule.occurrences(once, YearMonth.of(2027, 2)).size)
    }

    @Test
    fun mudarDespesaDoDia31EmMesCurtoNaoEncolheODia() {
        val rent = Expense(1, "Aluguel", 100, day("2027-01-31"), true)
        val parts = ExpenseSchedule.startingAt(rent, YearMonth.of(2027, 4))
        assertEquals(listOf("2027-04-30", "2027-05-31"), parts.map { it.firstDate.toString() })
        assertEquals(listOf(false, true), parts.map { it.monthly })
        val ending = rent.copy(endMonth = YearMonth.of(2027, 4))
        assertEquals(1, ExpenseSchedule.startingAt(ending, YearMonth.of(2027, 4)).size)
        assertEquals(
            day("2027-05-31"),
            ExpenseSchedule.startingAt(rent, YearMonth.of(2027, 5)).single().firstDate,
        )
    }
}
