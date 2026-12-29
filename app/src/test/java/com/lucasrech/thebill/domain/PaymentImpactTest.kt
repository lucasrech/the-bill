package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Installment
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.Settings
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.domain.usecase.PaymentChange
import com.lucasrech.thebill.domain.usecase.PaymentImpact
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class PaymentImpactTest {
    private val jan = YearMonth.of(2027, 1)
    private val today = LocalDate.parse("2027-01-20")

    private fun purchase(id: Long, cents: Long) = Purchase(
        id = id, cardId = 1, date = today, supplier = "F", totalCents = cents, items = emptyList(),
        installments = listOf(Installment(1, jan, today, cents)),
    )

    private fun paid(id: Long, day: Int, cents: Long) =
        InvoicePayment(1, jan, LocalDate.of(2027, 1, day), cents, id)

    @Test
    fun doisPagamentosSomamNaFatura() {
        val invoice = Invoices.build(listOf(purchase(1, 1_050)), listOf(paid(1, 10, 1_000), paid(2, 15, 50))).single()
        assertEquals(0L, invoice.openCents)
    }

    @Test
    fun excluirCompraPagaTiraSoOValorDelaComecandoPeloMaisRecente() {
        val both = listOf(purchase(1, 1_000), purchase(2, 300))
        val payments = listOf(paid(1, 10, 1_200), paid(2, 15, 100))
        val changes = PaymentImpact.changes(both, both.take(1), payments)
        assertEquals(listOf(PaymentChange(2, 0), PaymentChange(1, 1_000)), changes)
        assertEquals(300L, PaymentImpact.removedCents(changes, payments))
    }

    @Test
    fun excluirCompraAindaNaoPagaNaoMexeNosPagamentos() {
        val both = listOf(purchase(1, 1_000), purchase(2, 300))
        assertEquals(emptyList<PaymentChange>(), PaymentImpact.changes(both, both.take(1), listOf(paid(1, 10, 1_000))))
    }

    @Test
    fun saldoInformadoHojeNaoSomaDeNovoOQueJaFoiLancado() {
        val payments = listOf(paid(1, 20, 300))
        assertEquals(1_300L, CashFlow.openingFor(1_000, today, today, payments, emptyList(), emptyList()))
        assertEquals(1_000L, CashFlow.openingFor(1_000, today.minusDays(1), today, payments, emptyList(), emptyList()))
    }

    @Test
    fun compraForaDoCartaoSaiDoSaldoNaDataENaoViraFatura() {
        val outside = purchase(9, 400).copy(cardId = OTHER_PAYMENT_ID)
        val settings = Settings(1_000, today.minusDays(5), 3)
        assertEquals(emptyList<Any>(), Invoices.build(listOf(outside), emptyList()))
        fun balance(day: LocalDate) =
            CashFlow.currentBalance(day, settings, emptyList(), emptyList(), emptyList(), listOf(outside))
        assertEquals(600L, balance(today))
        assertEquals(1_000L, balance(today.minusDays(1)))
    }
}
