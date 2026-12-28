package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Alert
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.usecase.AlertDismissal
import com.lucasrech.thebill.domain.usecase.CardOverview
import com.lucasrech.thebill.domain.usecase.InvoiceCalendar
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardViewsTest {
    private val card = Card(1, "Teste", closingDay = 10, dueDay = 17, limitCents = 100_000)

    private fun invoice(due: String, total: Long, paid: Long = 0) =
        Invoice(1, YearMonth.from(LocalDate.parse(due)), LocalDate.parse(due), total, paid)

    @Test
    fun resumoDoCartao() {
        val invoices = listOf(invoice("2027-01-17", 30_000, 30_000), invoice("2027-02-17", 20_000))
        val summary = CardOverview.summaries(listOf(card), invoices, LocalDate.parse("2027-01-10")).single()
        assertEquals(20_000L, summary.usedCents)
        assertEquals(80_000L, summary.availableCents)
        assertEquals(LocalDate.parse("2027-02-17"), summary.nextInvoice?.dueDate)
        assertEquals(LocalDate.parse("2027-02-10"), summary.nextClosing)
        assertEquals(LocalDate.parse("2027-02-17"), summary.buyingTodayDue)
    }

    @Test
    fun fechamentoEmMesCurto() = assertEquals(
        LocalDate.parse("2027-02-28"),
        CardOverview.nextClosing(card.copy(closingDay = 31), LocalDate.parse("2027-02-01")),
    )

    @Test
    fun gradeDoMesComecaNoDomingo() {
        val grid = InvoiceCalendar.grid(YearMonth.of(2027, 1)) // 1º de janeiro de 2027 é sexta
        assertNull(grid[0][4])
        assertEquals(LocalDate.parse("2027-01-01"), grid[0][5])
        assertEquals(31, grid.flatten().filterNotNull().size)
        assertEquals(true, grid.all { it.size == 7 })
    }

    @Test
    fun anoTemDozeMesesComAsFaturasNoMesCerto() {
        val year = InvoiceCalendar.year(listOf(invoice("2027-03-17", 500)), 2027)
        assertEquals(12, year.size)
        assertEquals(1, year[2].second.size)
        assertEquals(0, year[3].second.size)
    }

    @Test
    fun valoresCurtos() {
        assertEquals("850", InvoiceCalendar.shortValue(85_099))
        assertEquals("1 mil", InvoiceCalendar.shortValue(100_000))
        assertEquals("1,2 mil", InvoiceCalendar.shortValue(125_000))
        assertEquals("15 mil", InvoiceCalendar.shortValue(1_500_000))
    }

    @Test
    fun avisoOcultoVoltaSeOValorMudar() {
        val alert = Alert("negative:2027-03", Alert.Kind.NEGATIVE_MONTH, "Março", "Faltam R$ 10,00")
        val dismissed = setOf(AlertDismissal.id(alert))
        assertEquals(0, AlertDismissal.visible(listOf(alert), dismissed).size)
        val worse = alert.copy(message = "Faltam R$ 90,00")
        assertEquals(1, AlertDismissal.visible(listOf(worse), dismissed).size)
    }
}
