package com.lucasrech.thebill.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import com.lucasrech.thebill.backup.BackupManager
import com.lucasrech.thebill.domain.model.Alert
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.usecase.Alerts
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.ui.common.AlertBanner
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.AppIconButton
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.common.ptBr
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

private const val MAX_ALERTS = 3
private const val BACKUP_AFTER_DAYS = 30L

private class HomeData(
    val alerts: List<Alert>,
    /** Próximo mês (a partir deste) com fatura em aberto; nulo se não há. */
    val payMonth: YearMonth?,
    val payInvoices: List<Invoice>,
    val cardNames: Map<Long, String>,
    /** Saldo previsto no fim deste mês. */
    val monthEndBalance: Long,
    val lowStock: Int,
    val needsBackup: Boolean,
    val lastBackup: LocalDate?,
)

private fun load(app: AppGraph, backup: BackupManager, today: LocalDate): HomeData {
    val cards = app.cards.cards()
    val purchases = app.purchases.purchases()
    val payments = app.invoices.payments()
    val invoices = Invoices.build(purchases, payments)
    val settings = app.settings.settings()
    val sales = app.sales.sales()
    val expenses = app.expenses.expenses()
    val forecast = CashFlow.forecast(
        today, settings, invoices, payments, sales, expenses, app.expenses.payments(),
    )
    val open = invoices.filter { it.openCents > 0 }
    val payMonth = open.map { it.month }.filter { it >= YearMonth.from(today) }.minOrNull()
    val levels = app.stock.levels()
    val lastBackup = backup.lastBackup()
    val hasData = cards.isNotEmpty() || levels.isNotEmpty() || sales.isNotEmpty() || expenses.isNotEmpty()
    return HomeData(
        alerts = Alerts.evaluate(today, settings.alertDays, cards, invoices, forecast),
        payMonth = payMonth,
        payInvoices = open.filter { it.month == payMonth },
        cardNames = cards.associate { it.id to it.nickname },
        monthEndBalance = forecast.first().endBalanceCents,
        lowStock = levels.count { it.low },
        needsBackup = hasData && (lastBackup == null || lastBackup.plusDays(BACKUP_AFTER_DAYS) < today),
        lastBackup = lastBackup,
    )
}

/** Tela do alerta: a chave de fatura é "tipo:cartão:AAAA-MM". */
private fun Alert.target(): Screen {
    if (kind == Alert.Kind.NEGATIVE_MONTH) return Screen.CashFlow
    val parts = key.split(':')
    return Screen.InvoiceDetail(parts[1].toLong(), parts[2])
}

@Composable
fun HomeRoute(screen: Screen.Home, app: AppGraph, nav: Navigator, backup: BackupManager) {
    val today = LocalDate.now()
    val data = remember(screen, nav.dataVersion, today) { load(app, backup, today) }

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppTopBar("The Bill", action = {
                AppIconButton(R.drawable.ic_settings, "Ajustes", { nav.go(Screen.Settings) })
            })

            data.alerts.take(MAX_ALERTS).forEach { alert ->
                val tone = if (alert.kind == Alert.Kind.INVOICE_DUE) Tone.WARNING else Tone.DANGER
                AlertBanner("${alert.title} · ${alert.message}", tone) { nav.go(alert.target()) }
            }
            val more = data.alerts.size - MAX_ALERTS
            if (more > 0) {
                SecondaryButton(if (more == 1) "Ver mais 1 alerta" else "Ver mais $more alertas") {
                    // As faturas vêm primeiro na lista; o que sobra diz para onde ir.
                    val next = data.alerts[MAX_ALERTS]
                    nav.go(if (next.kind == Alert.Kind.NEGATIVE_MONTH) Screen.CashFlow else Screen.Invoices)
                }
            }

            ToPay(data, today, nav)

            val negative = data.monthEndBalance < 0
            AmountSummary(
                "Saldo previsto no fim do mês · ${if (negative) "Negativo" else "Positivo"}",
                data.monthEndBalance,
                if (negative) Tone.DANGER else Tone.OK,
            )

            if (data.lowStock > 0) {
                val text = if (data.lowStock == 1) "1 produto" else "${data.lowStock} produtos"
                AlertBanner("Estoque baixo: $text") { nav.go(Screen.Stock) }
            }
            if (data.needsBackup) {
                val text = data.lastBackup?.let { "Último backup em ${it.brazilian()}" }
                    ?: "Você nunca fez backup"
                AlertBanner("$text. Toque para salvar.") { nav.go(Screen.Settings) }
            }

            SecondaryButton("Meus cartões") { nav.go(Screen.Cards) }
            SecondaryButton("Ajustes e backup") { nav.go(Screen.Settings) }
        }
        BottomActionBar {
            BigButton("Nova venda") {
                // Passa por Vendas: ao concluir, volta à lista, que oferece "Desfazer".
                nav.go(Screen.Sales)
                nav.go(Screen.SaleNew)
            }
        }
    }
}

@Composable
private fun ToPay(data: HomeData, today: LocalDate, nav: Navigator) {
    val month = data.payMonth
    SectionCard {
        if (month == null) {
            Title("A pagar")
            Text("Nenhuma fatura em aberto deste mês em diante.")
        } else {
            val name = month.month.getDisplayName(TextStyle.FULL, ptBr)
            Title(if (month.year == today.year) "A pagar em $name" else "A pagar em $name de ${month.year}")
            Text(
                Money.format(data.payInvoices.sumOf { it.openCents }),
                style = MaterialTheme.typography.displaySmall,
            )
            data.payInvoices.forEach {
                Text(
                    "${data.cardNames[it.cardId].orEmpty()} ${Money.format(it.openCents)} · " +
                        "vence ${it.dueDate.brazilian()}",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        SecondaryButton("Ver todas as faturas") { nav.go(Screen.Invoices) }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}
