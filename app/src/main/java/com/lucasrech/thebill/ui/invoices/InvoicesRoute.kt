package com.lucasrech.thebill.ui.invoices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.ui.common.AlertBanner
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.MonthSelector
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth

/**
 * Faturas de um mês. Sem barra superior: é o conteúdo da aba Faturas do Caixa.
 * É uma LazyColumn; não colocar dentro de outra rolagem vertical.
 */
@Composable
fun InvoicesRoute(screen: Screen.Invoices, app: AppGraph, nav: Navigator) {
    val cards = remember(screen, nav.dataVersion) { app.cards.cards() }
    val payments = remember(screen, nav.dataVersion) { app.invoices.payments() }
    val invoices = remember(screen, nav.dataVersion) {
        Invoices.build(app.purchases.purchases(), payments)
    }
    val alertDays = remember(screen, nav.dataVersion) { app.settings.settings().alertDays }
    val today = LocalDate.now()

    // Começa no próximo mês (a partir deste) com algo a pagar.
    var monthText by rememberSaveable {
        val current = YearMonth.from(today)
        val next = invoices.filter { it.openCents > 0 && it.month >= current }.minOfOrNull { it.month }
        mutableStateOf((next ?: current).toString())
    }
    val month = YearMonth.parse(monthText)
    val ofMonth = invoices.filter { it.month == month }
    val overdue = invoices.filter { it.openCents > 0 && it.dueDate < today && it.month != month }
    val byId = cards.associateBy { it.id }
    // Pagamentos mantidos depois de a compra sair: continuam visíveis para poder desfazer.
    val alone = payments.filter { payment ->
        payment.invoice == month && ofMonth.none { it.cardId == payment.cardId }
    }.groupBy { it.cardId }.toList()

    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { MonthSelector(month) { monthText = it.toString() } }
        if (overdue.isNotEmpty()) {
            item {
                val text = if (overdue.size == 1) "1 fatura vencida em outro mês" else
                    "${overdue.size} faturas vencidas em outros meses"
                AlertBanner("$text: ${Money.format(overdue.sumOf { it.openCents })}", Tone.DANGER) {
                    monthText = overdue.minOf { it.month }.toString()
                }
            }
        }
        if (ofMonth.isEmpty()) {
            item {
                val next = invoices.filter { it.month > month && it.openCents > 0 }.minOfOrNull { it.month }
                EmptyState("Nada a pagar neste mês.", next?.let { "Próximo mês com fatura" }) {
                    if (next != null) monthText = next.toString()
                }
            }
        } else {
            item {
                AmountSummary("Falta pagar no mês", ofMonth.sumOf { it.openCents })
            }
            if (ofMonth.any { it.paidCents > 0 }) {
                item { Text("Total das faturas do mês: ${Money.format(ofMonth.sumOf { it.totalCents })}") }
            }
            items(ofMonth, key = { it.cardId }) { invoice ->
                val card = byId[invoice.cardId]
                val name = card?.nickname.orEmpty()
                val (status, tone) = invoiceStatus(invoice, card, today, alertDays)
                val value = Money.format(invoice.totalCents)
                val due = "vence ${invoice.dueDate.brazilian()}"
                ItemCard(
                    title = name,
                    subtitle = due.replaceFirstChar { it.uppercase() },
                    trailing = value,
                    badge = status,
                    badgeTone = tone,
                    spoken = "$name, $value, $due, $status",
                    onClick = { nav.go(Screen.InvoiceDetail(invoice.cardId, invoice.month.toString())) },
                )
            }
        }
        items(alone, key = { "pago-${it.first}" }) { (cardId, paid) ->
            ItemCard(
                title = byId[cardId]?.nickname.orEmpty(),
                subtitle = "Pagamento sem compras nesta fatura",
                trailing = Money.format(paid.sumOf { it.amountCents }),
                onClick = { nav.go(Screen.InvoiceDetail(cardId, month.toString())) },
            )
        }
        item { SecondaryButton("Meus cartões") { nav.go(Screen.Cards) } }
    }
}
