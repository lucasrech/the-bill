package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.ExpensePayment
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.Receivable
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.model.SaleItem
import com.lucasrech.thebill.domain.report.BalanceReports
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceReportTest {
    private val jan = YearMonth.of(2027, 1)
    private val today = LocalDate.parse("2027-02-10")

    private fun report(from: YearMonth = jan, to: YearMonth = jan.plusMonths(1)) = BalanceReports.build(
        from, to, today,
        cards = emptyList(),
        purchases = emptyList(),
        invoices = emptyList(),
        invoicePayments = listOf(InvoicePayment(1, jan, LocalDate.parse("2027-01-17"), 3_000)),
        sales = listOf(
            Sale(
                id = 1,
                date = LocalDate.parse("2027-01-05"),
                method = PaymentMethod.CREDIT,
                customer = "",
                totalCents = 10_000,
                items = listOf(SaleItem(1, "Arroz", 2_000, 5_000, 3_000)),
                receivables = listOf(
                    Receivable(1, 1, LocalDate.parse("2027-02-05"), 5_000, LocalDate.parse("2027-02-05")),
                    Receivable(1, 2, LocalDate.parse("2027-03-05"), 5_000, LocalDate.parse("2027-03-05")),
                ),
            ),
        ),
        expensePayments = listOf(ExpensePayment(1, jan, LocalDate.parse("2027-01-20"), 500)),
        stock = emptyList(),
    )

    @Test
    fun separaVendaRecebimentoESaidasPorMes() {
        val (january, february) = report().months
        assertEquals(10_000L, january.salesCents)
        assertEquals(4_000L, january.grossProfitCents)
        assertEquals(-3_500L, january.cashResultCents)
        assertEquals(5_000L, february.receivedCents)
        assertEquals(1_500L, report().cashResultCents)
    }

    @Test
    fun recebimentoFuturoNaoConta() =
        assertEquals(0L, report(jan.plusMonths(2), jan.plusMonths(2)).receivedCents)

    @Test
    fun documentoTemResumoEUmBlocoPorMes() {
        val headings = BalanceReports.lines(report()).filter { it.heading }.map { it.label }
        assertEquals(
            listOf("Resumo do período", "Janeiro de 2027", "Fevereiro de 2027", "Posição na data do relatório"),
            headings,
        )
    }

    @Test
    fun recusaPeriodoInvalidoEEmailErrado() {
        assertThrows(IllegalArgumentException::class.java) { report(jan, jan.minusMonths(1)) }
        assertThrows(IllegalArgumentException::class.java) { report(jan, jan.plusMonths(24)) }
        assertTrue(BalanceReports.isEmail(" dono@loja.com.br "))
        assertTrue(!BalanceReports.isEmail("dono@loja"))
    }
}
