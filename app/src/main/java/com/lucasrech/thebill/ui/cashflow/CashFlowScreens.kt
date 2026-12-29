package com.lucasrech.thebill.ui.cashflow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.MonthForecast
import com.lucasrech.thebill.domain.model.Settings
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.ui.common.AlertBanner
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.DateField
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.MoneyField
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.StatusLabel
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.invoices.InvoicesRoute
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import com.lucasrech.thebill.ui.theme.extraColors
import java.time.LocalDate
import kotlin.math.abs

private val tabs = listOf("12 meses", "Faturas", "Despesas")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashFlowRoute(screen: Screen.CashFlow, app: AppGraph, nav: Navigator) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Caixa", Modifier.padding(horizontal = 16.dp), onBack = { nav.back() })
        PrimaryTabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { index, label ->
                Tab(selected = tab == index, onClick = { tab = index }) {
                    // Sem altura fixa, para o texto não cortar com fonte grande.
                    Box(Modifier.heightIn(min = 48.dp).padding(8.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> ForecastTab(app, nav, onExpenses = { tab = 2 })
                1 -> InvoicesRoute(Screen.Invoices, app, nav)
                else -> ExpensesContent(app, nav, standalone = false)
            }
        }
    }
}

private class ForecastData(
    val settings: Settings,
    val balance: Long,
    val months: List<MonthForecast>,
    val cardNames: Map<Long, String>,
    val empty: Boolean,
    /** Converte o valor informado no saldo do começo do dia escolhido. */
    val openingFor: (Long, LocalDate) -> Long,
)

private fun loadForecast(app: AppGraph, today: LocalDate): ForecastData {
    val settings = app.settings.settings()
    val purchases = app.purchases.purchases()
    val payments = app.invoices.payments()
    val sales = app.sales.sales()
    val expenses = app.expenses.expenses()
    val expensePayments = app.expenses.payments()
    return ForecastData(
        settings = settings,
        balance = CashFlow.currentBalance(today, settings, payments, sales, expensePayments, purchases),
        months = CashFlow.forecast(
            today, settings, Invoices.build(purchases, payments), payments, sales, expenses, expensePayments,
            purchases,
        ),
        cardNames = app.cards.cards().associate { it.id to it.nickname },
        empty = purchases.isEmpty() && sales.isEmpty() && expenses.isEmpty(),
        openingFor = { cents, date ->
            CashFlow.openingFor(cents, date, today, payments, sales, expensePayments, purchases)
        },
    )
}

@Composable
private fun ForecastTab(app: AppGraph, nav: Navigator, onExpenses: () -> Unit) {
    val today = LocalDate.now()
    val data = remember(nav.dataVersion, today) { loadForecast(app, today) }
    var informing by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf("") }
    val negatives = data.months.count { it.endBalanceCents < 0 }
    val largest = data.months.maxOf { abs(it.endBalanceCents) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmountSummary("Saldo hoje", data.balance, if (data.balance < 0) Tone.DANGER else Tone.NEUTRAL)
                Text(
                    "Saldo no começo de ${data.settings.openingDate.brazilian()}: " +
                        Money.format(data.settings.openingBalanceCents),
                    style = MaterialTheme.typography.bodyMedium,
                )
                SecondaryButton("Informar saldo", onClick = { informing = true })
            }
        }
        if (data.empty) {
            item {
                EmptyState("Registre compras, vendas e despesas para ver a previsão.", "Ver despesas", onExpenses)
            }
        } else {
            if (negatives > 0) {
                item {
                    AlertBanner(
                        if (negatives == 1) "1 mês fica negativo" else "$negatives meses ficam negativos",
                        Tone.DANGER,
                    )
                }
            }
            itemsIndexed(data.months) { index, month ->
                val key = month.month.toString()
                MonthCard(
                    month = month,
                    previous = if (index == 0) data.balance else data.months[index - 1].endBalanceCents,
                    fraction = if (largest == 0L) 0f else abs(month.endBalanceCents).toFloat() / largest,
                    cardNames = data.cardNames,
                    expanded = expanded == key,
                    onToggle = { expanded = if (expanded == key) "" else key },
                )
            }
            item {
                Text(
                    "Previsão com o que já foi registrado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (informing) {
        OpeningBalanceDialog(
            settings = data.settings,
            balance = data.balance,
            openingFor = data.openingFor,
            onSave = {
                app.settings.save(it)
                informing = false
                nav.dataChanged()
            },
            onDismiss = { informing = false },
        )
    }
}

@Composable
private fun MonthCard(
    month: MonthForecast,
    previous: Long,
    fraction: Float,
    cardNames: Map<Long, String>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val negative = month.endBalanceCents < 0
    val name = month.month.brazilian().replaceFirstChar { it.uppercase() }
    val value = Money.format(month.endBalanceCents)
    val situation = if (negative) "Negativo" else "Positivo"
    val color = if (negative) MaterialTheme.colorScheme.error else MaterialTheme.extraColors.success
    val spoken = "$name, saldo previsto " +
        (if (negative) "negativo ${value.removePrefix("-")}" else "$value, positivo")

    Card(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().semantics {
            stateDescription = if (expanded) "Detalhes abertos" else "Detalhes fechados"
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AmountLine(name, month.endBalanceCents, strong = true)
                StatusLabel(situation, if (negative) Tone.DANGER else Tone.OK)
                // Reforço visual; o valor e a situação já estão em texto.
                Box(
                    Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color))
                }
            }
            if (expanded) {
                HorizontalDivider()
                AmountLine("Saldo anterior", previous)
                AmountLine("+ Entradas", month.inflowCents)
                if (month.invoicesByCard.isEmpty()) AmountLine("- Faturas", 0)
                month.invoicesByCard.forEach { (cardId, cents) ->
                    AmountLine("- Fatura ${cardNames[cardId].orEmpty()}", cents)
                }
                AmountLine("- Outras despesas", month.expensesCents)
                AmountLine("= Saldo", month.endBalanceCents, strong = true)
            } else {
                Text("Toque para ver os detalhes", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun OpeningBalanceDialog(
    settings: Settings,
    balance: Long,
    openingFor: (Long, LocalDate) -> Long,
    onSave: (Settings) -> Unit,
    onDismiss: () -> Unit,
) {
    // Começa vazio: salvar sem digitar nada não pode mudar o saldo.
    var text by rememberSaveable { mutableStateOf("") }
    var owing by rememberSaveable { mutableStateOf(false) }
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var error by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Informar saldo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Saldo calculado hoje: ${Money.format(balance)}. Preencha só se o valor real for diferente.")
                Text(
                    if (date == LocalDate.now()) "Informe quanto você tem agora."
                    else "Informe quanto você tinha no começo desse dia.",
                )
                ChoiceChips(listOf("Tenho em caixa", "Estou devendo"), if (owing) 1 else 0) { owing = it == 1 }
                MoneyField("Valor", text, { text = it; error = "" })
                DateField("Data", date) { date = it; error = "" }
                if (error.isNotEmpty()) ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = Money.parse(text)
                when {
                    cents == null -> error = "Digite um valor, como 25,90."
                    date > LocalDate.now() -> error = "Escolha hoje ou um dia anterior."
                    else -> onSave(
                        settings.copy(
                            openingBalanceCents = openingFor(if (owing) -cents else cents, date),
                            openingDate = date,
                        ),
                    )
                }
            }) { Text("Salvar saldo") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
