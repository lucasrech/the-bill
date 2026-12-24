package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.usecase.InvoiceCalculator
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class InvoiceCalculatorTest {
    private fun card(closing: Int, due: Int) = Card(1, "Teste", closing, due, 0)
    private fun first(closing: Int, due: Int, date: String) =
        InvoiceCalculator.firstInvoice(card(closing, due), LocalDate.parse(date))

    @Test
    fun antesDoFechamentoEntraNaFaturaAtual() =
        assertEquals(YearMonth.of(2027, 1), first(10, 17, "2027-01-09"))

    @Test
    fun noDiaDoFechamentoVaiParaASeguinte() =
        assertEquals(YearMonth.of(2027, 2), first(10, 17, "2027-01-10"))

    @Test
    fun vencimentoNoMesSeguinteAoFechamento() {
        assertEquals(YearMonth.of(2027, 2), first(28, 5, "2027-01-15"))
        assertEquals(YearMonth.of(2027, 3), first(28, 5, "2027-01-28"))
    }

    @Test
    fun viradaDeAno() = assertEquals(YearMonth.of(2027, 1), first(20, 27, "2026-12-24"))

    @Test
    fun fechamentoDia31EmFevereiro() {
        assertEquals(YearMonth.of(2027, 3), first(31, 8, "2027-02-27"))
        assertEquals(YearMonth.of(2027, 4), first(31, 8, "2027-02-28"))
    }

    @Test
    fun centavosSobrandoNasPrimeirasParcelas() {
        assertEquals(listOf(3334L, 3333L, 3333L), InvoiceCalculator.split(10000, 3))
        assertEquals(10001L, InvoiceCalculator.split(10001, 7).sum())
    }

    @Test
    fun parcelasEmMesesSeguidosComVencimentoAjustado() {
        val parcelas = InvoiceCalculator.installments(card(20, 30), 300, 3, YearMonth.of(2027, 1))
        assertEquals(
            listOf("2027-01-30", "2027-02-28", "2027-03-30"),
            parcelas.map { it.dueDate.toString() },
        )
    }
}
