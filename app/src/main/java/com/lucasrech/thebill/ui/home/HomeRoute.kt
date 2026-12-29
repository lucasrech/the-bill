package com.lucasrech.thebill.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import com.lucasrech.thebill.backup.BackupManager
import com.lucasrech.thebill.domain.model.Alert
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.usecase.AlertDismissal
import com.lucasrech.thebill.domain.usecase.Alerts
import com.lucasrech.thebill.domain.usecase.CardOverview
import com.lucasrech.thebill.domain.usecase.CardSummary
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.AppIconButton
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.BrandLogo
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.common.StatusLabel
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.invoices.invoiceStatus
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth

private const val BACKUP_AFTER_DAYS = 30L

private class Dashboard(
    val alerts: List<Alert>,
    val cards: List<CardSummary>,
    val months: List<Pair<YearMonth, Long>>,
    val openCents: Long,
    val alertDays: Int,
    /** Texto do lembrete de backup; nulo se não precisa. */
    val backupText: String?,
)

private fun load(app: AppGraph, backup: BackupManager, today: LocalDate): Dashboard {
    val cards = app.cards.cards()
    val payments = app.invoices.payments()
    val purchases = app.purchases.purchases()
    val invoices = Invoices.build(purchases, payments)
    val settings = app.settings.settings()
    val forecast = CashFlow.forecast(
        today, settings, invoices, payments, app.sales.sales(), app.expenses.expenses(), app.expenses.payments(),
        purchases,
    )
    val last = backup.lastBackup()
    val needsBackup = cards.isNotEmpty() && (last == null || last.plusDays(BACKUP_AFTER_DAYS) < today)
    return Dashboard(
        alerts = Alerts.evaluate(today, settings.alertDays, cards, invoices, forecast),
        cards = CardOverview.summaries(cards, invoices, today),
        months = CardOverview.openByMonth(invoices, YearMonth.from(today)),
        openCents = invoices.sumOf { it.openCents },
        alertDays = settings.alertDays,
        backupText = when {
            !needsBackup -> null
            last == null -> "Você nunca fez backup. Toque para salvar."
            else -> "Último backup em ${last.brazilian()}. Toque para salvar."
        },
    )
}

/** Tela do alerta: a chave de fatura é "tipo:cartão:AAAA-MM". */
private fun Alert.target(): Screen {
    if (kind == Alert.Kind.NEGATIVE_MONTH) return Screen.CashFlow
    val parts = key.split(':')
    return Screen.InvoiceDetail(parts[1].toLong(), parts[2])
}

/** Painel dos cartões. */
@Composable
fun HomeRoute(screen: Screen.Home, app: AppGraph, nav: Navigator, backup: BackupManager) {
    val today = LocalDate.now()
    val data = remember(screen, nav.dataVersion, today) { load(app, backup, today) }
    val context = LocalContext.current
    val store = remember { DismissedAlerts(context) }
    var dismissed by remember { mutableStateOf(store.all()) }
    fun dismiss(id: String) {
        store.add(id)
        dismissed = store.all()
    }

    val alerts = AlertDismissal.visible(data.alerts, dismissed)
    // O lembrete de backup ocultado volta no mês seguinte.
    val backupId = "backup|${YearMonth.from(today)}"
    val showBackup = data.backupText != null && backupId !in dismissed
    val hidden = (data.alerts.size - alerts.size) + if (data.backupText != null && !showBackup) 1 else 0

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandLogo(Modifier.statusBarsPadding().padding(top = 8.dp))
            AppTopBar("Meus cartões", statusBarPadding = false, action = {
                AppIconButton(R.drawable.ic_settings, "Ajustes", { nav.go(Screen.Settings) })
            })

            alerts.forEach { alert ->
                key(AlertDismissal.id(alert)) {
                    val tone = if (alert.kind == Alert.Kind.INVOICE_DUE) Tone.WARNING else Tone.DANGER
                    DismissibleAlert(
                        text = "${alert.title} · ${alert.message}",
                        tone = tone,
                        onDismiss = { dismiss(AlertDismissal.id(alert)) },
                        onClick = { nav.go(alert.target()) },
                    )
                }
            }
            if (showBackup) {
                key(backupId) {
                    DismissibleAlert(
                        text = data.backupText.orEmpty(),
                        tone = Tone.WARNING,
                        onDismiss = { dismiss(backupId) },
                        onClick = { nav.go(Screen.Settings) },
                    )
                }
            }
            if (hidden > 0) {
                val text = if (hidden == 1) "Mostrar 1 aviso oculto" else "Mostrar $hidden avisos ocultos"
                SecondaryButton(text) {
                    store.clear()
                    dismissed = emptySet()
                }
            }

            if (data.cards.isEmpty()) {
                EmptyState("Cadastre seu primeiro cartão para acompanhar as faturas.", "Novo cartão") {
                    nav.go(Screen.CardEdit())
                }
            } else {
                AmountSummary("Em aberto nos cartões", data.openCents)
                data.cards.forEach { CardPanel(it, data.alertDays, today, nav) }
                NextMonths(data.months)
                SecondaryButton("Ver faturas") { nav.go(Screen.Invoices) }
                SecondaryButton("Gerenciar cartões") { nav.go(Screen.Cards) }
            }
        }
        if (data.cards.isNotEmpty()) {
            BottomActionBar { BigButton("Nova compra") { nav.go(Screen.PurchaseEdit()) } }
        }
    }
}

@Composable
private fun CardPanel(summary: CardSummary, alertDays: Int, today: LocalDate, nav: Navigator) {
    val card = summary.card
    SectionCard {
        Title(card.nickname)

        val invoice = summary.nextInvoice
        if (invoice == null) {
            Text("Nada em aberto.")
        } else {
            val (status, tone) = invoiceStatus(invoice, card, today, alertDays)
            Text(Money.format(invoice.openCents), style = MaterialTheme.typography.headlineMedium)
            Text("Vence ${invoice.dueDate.brazilian()}")
            StatusLabel(status, tone)
        }

        val used = if (card.limitCents > 0) summary.usedCents.toFloat() / card.limitCents else 0f
        LinearProgressIndicator(
            progress = { used.coerceIn(0f, 1f) },
            // O texto abaixo já diz o mesmo para o TalkBack.
            modifier = Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
            color = if (used > 0.8f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        Text("Usado ${Money.format(summary.usedCents)} de ${Money.format(card.limitCents)}")
        Text("Disponível ${Money.format(summary.availableCents)}")

        val days = if (summary.daysToClosing == 1L) "amanhã" else "em ${summary.daysToClosing} dias"
        Text("Fecha $days (${summary.nextClosing.brazilian()})")
        Text("Comprando hoje, paga em ${summary.buyingTodayDue.brazilian()}")

        if (invoice != null) {
            SecondaryButton("Ver fatura de ${card.nickname}") {
                nav.go(Screen.InvoiceDetail(card.id, invoice.month.toString()))
            }
        }
    }
}

@Composable
private fun NextMonths(months: List<Pair<YearMonth, Long>>) {
    val max = months.maxOf { it.second }
    SectionCard {
        Title("Próximos 6 meses")
        months.forEach { (month, cents) ->
            Text("${month.brazilian().replaceFirstChar { it.uppercase() }}: ${Money.format(cents)}")
            LinearProgressIndicator(
                progress = { if (max > 0) cents.toFloat() / max else 0f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}
