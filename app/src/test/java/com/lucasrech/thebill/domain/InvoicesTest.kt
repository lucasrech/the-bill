package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.usecase.InvoiceCalculator
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.domain.usecase.PurchaseEdits
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class InvoicesTest {
    private val card = Card(1, "Loja", 10, 17, 100_000)
    private val january = YearMonth.of(2027, 1)
    private val date = LocalDate.of(2027, 1, 2)

    private fun purchase(total: Long, count: Int, first: YearMonth = january) =
        Purchase(1, 1, date, "F", total, emptyList(), InvoiceCalculator.installments(card, total, count, first))

    @Test
    fun somaPorCartaoEMesComPagamentoParcial() {
        val invoices = Invoices.build(
            listOf(purchase(30_000, 3), purchase(5_000, 1)),
            listOf(InvoicePayment(1, january, date, 12_000)),
        )
        assertEquals(3, invoices.size)
        assertEquals(15_000L, invoices[0].totalCents)
        assertEquals(3_000L, invoices[0].openCents)
        assertEquals(LocalDate.of(2027, 1, 17), invoices[0].dueDate)
        assertEquals(100_000L - 23_000L, Invoices.availableLimit(card, invoices))
    }

    @Test
    fun pagamentoAMaisNaoFicaNegativo() {
        val invoices = Invoices.build(listOf(purchase(100, 1)), listOf(InvoicePayment(1, january, date, 500)))
        assertEquals(0L, invoices.single().openCents)
    }

    @Test
    fun edicaoSemMudancaMantemParcelas() {
        val old = purchase(30_000, 3)
        val changedCard = card.copy(dueDay = 20)
        assertSame(old.installments, PurchaseEdits.installments(old, changedCard, date, 30_000, 3, january))
        assertNotEquals(
            old.installments,
            PurchaseEdits.installments(old, changedCard, date, 30_001, 3, january),
        )
    }

    @Test
    fun ajusteManualDaPrimeiraFatura() {
        assertEquals(0, PurchaseEdits.invoiceShift(card, purchase(100, 1)))
        assertEquals(2, PurchaseEdits.invoiceShift(card, purchase(100, 1, january.plusMonths(2))))
    }
}
