package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Expense
import com.lucasrech.thebill.domain.model.ExpensePayment
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.model.Settings
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.SaleSchedule
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class CashFlowTest {
    private fun day(text: String) = LocalDate.parse(text)
    private val today = day("2026-12-24")
    private val settings = Settings(1_000, day("2026-12-01"), 3)

    private fun sale(method: PaymentMethod, date: String, total: Long, count: Int = 1, due: String = date) =
        Sale(1, day(date), method, "c", total, emptyList(),
            SaleSchedule.receivables(method, day(date), total, count, day(due)))

    private fun invoice(due: String, total: Long, paid: Long = 0) =
        Invoice(7, YearMonth.from(day(due)), day(due), total, paid)

    @Test
    fun saldoAtualSoContaDaDataInicialAteHoje() {
        val sales = listOf(
            sale(PaymentMethod.CASH, "2026-11-30", 500),
            sale(PaymentMethod.PIX, "2026-12-01", 200),
            sale(PaymentMethod.CREDIT, "2026-11-10", 100),
            sale(PaymentMethod.CREDIT, "2026-12-10", 900),
        )
        val paidInvoices = listOf(
            InvoicePayment(7, YearMonth.of(2026, 11), day("2026-11-17"), 5_000),
            InvoicePayment(7, YearMonth.of(2026, 12), day("2026-12-17"), 300),
        )
        val paidExpenses = listOf(ExpensePayment(1, YearMonth.of(2026, 12), today, 50))
        assertEquals(1_000L + 200 + 100 - 300 - 50,
            CashFlow.currentBalance(today, settings, paidInvoices, sales, paidExpenses))
    }

    @Test
    fun atrasadosNoMesAtualMenosFiadoEViradaDeAno() {
        val sales = listOf(
            sale(PaymentMethod.STORE_CREDIT, "2026-11-01", 700, due = "2026-12-01"),
            sale(PaymentMethod.STORE_CREDIT, "2026-12-01", 400, due = "2027-01-05"),
        )
        val result = CashFlow.forecast(
            today, settings,
            listOf(invoice("2026-11-17", 100), invoice("2027-01-17", 250, 50)),
            emptyList(), sales, emptyList(), emptyList(),
        )
        assertEquals(12, result.size)
        assertEquals(YearMonth.of(2027, 11), result.last().month)
        assertEquals(0L, result[0].inflowCents)
        assertEquals(mapOf(7L to 100L), result[0].invoicesByCard)
        assertEquals(900L, result[0].endBalanceCents)
        assertEquals(400L, result[1].inflowCents)
        assertEquals(1_100L, result[1].endBalanceCents)
        assertEquals(1_100L, result.last().endBalanceCents)
    }

    @Test
    fun pagoNaoContaDuasVezes() {
        val rent = Expense(1, "Aluguel", 100, day("2026-12-05"), true)
        val expensePaid = listOf(ExpensePayment(1, YearMonth.of(2026, 12), day("2026-12-05"), 100))
        val invoicePaid = listOf(InvoicePayment(7, YearMonth.of(2026, 12), day("2026-12-17"), 300))
        val result = CashFlow.forecast(
            today, settings, listOf(invoice("2026-12-17", 300, 300)), invoicePaid, emptyList(),
            listOf(rent), expensePaid, months = 2,
        )
        assertEquals(1_000L - 400, result[0].endBalanceCents)
        assertEquals(0L, result[0].expensesCents)
        assertEquals(100L, result[1].expensesCents)
    }

    @Test
    fun pagamentoComDataFuturaContaNoMesDele() {
        val payment = listOf(InvoicePayment(7, YearMonth.of(2027, 1), day("2027-01-17"), 300))
        val result = CashFlow.forecast(
            today, settings, listOf(invoice("2027-01-17", 300, 300)), payment, emptyList(),
            emptyList(), emptyList(), months = 2,
        )
        assertEquals(1_000L, result[0].endBalanceCents)
        assertEquals(700L, result[1].endBalanceCents)
    }

    @Test
    fun dataSugeridaDePagamento() {
        assertEquals(day("2026-11-17"), CashFlow.suggestedPaymentDate(day("2026-11-17"), today))
        assertEquals(today, CashFlow.suggestedPaymentDate(day("2027-01-17"), today))
    }
}
