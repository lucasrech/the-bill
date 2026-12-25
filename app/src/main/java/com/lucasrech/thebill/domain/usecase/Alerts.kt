package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Alert
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.MonthForecast
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object Alerts {
    private val ptBr = Locale.forLanguageTag("pt-BR")
    private val dayFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", ptBr)
    private val monthFormat = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", ptBr)

    /**
     * Faturas atrasadas, depois as que vencem em até [alertDays] dias, depois os meses negativos.
     * A chave muda no dia do vencimento, para a notificação repetir nesse dia.
     */
    fun evaluate(
        today: LocalDate,
        alertDays: Int,
        cards: List<Card>,
        invoices: List<Invoice>,
        forecast: List<MonthForecast>,
    ): List<Alert> {
        val names = cards.associate { it.id to it.nickname }
        val open = invoices.filter { it.openCents > 0 }.sortedBy { it.dueDate }
        val overdue = open.filter { it.dueDate < today }.map {
            Alert(
                key = "overdue:${it.cardId}:${it.month}",
                kind = Alert.Kind.INVOICE_OVERDUE,
                title = "Fatura ${names[it.cardId].orEmpty()} atrasada",
                message = "${Money.format(it.openCents)} venceu em ${it.dueDate.format(dayFormat)}",
            )
        }
        val due = open.mapNotNull {
            val days = ChronoUnit.DAYS.between(today, it.dueDate)
            if (days < 0 || days > alertDays) return@mapNotNull null
            val whenText = when (days) {
                0L -> "hoje"
                1L -> "amanhã"
                else -> "em $days dias"
            }
            Alert(
                key = "${if (days == 0L) "due-today" else "due"}:${it.cardId}:${it.month}",
                kind = Alert.Kind.INVOICE_DUE,
                title = "Fatura ${names[it.cardId].orEmpty()} vence $whenText",
                message = "${Money.format(it.openCents)} em ${it.dueDate.format(dayFormat)}",
            )
        }
        val negative = forecast.filter { it.endBalanceCents < 0 }.map {
            val month = it.month.format(monthFormat).replaceFirstChar { c -> c.titlecase(ptBr) }
            Alert(
                key = "negative:${it.month}",
                kind = Alert.Kind.NEGATIVE_MONTH,
                title = "$month fica negativo",
                message = "Faltam ${Money.format(-it.endBalanceCents)}",
            )
        }
        return overdue + due + negative
    }
}
