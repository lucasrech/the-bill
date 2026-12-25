package com.lucasrech.thebill.ui.cashflow

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Expense
import com.lucasrech.thebill.domain.model.ExpensePayment
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.ExpenseSchedule
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DateField
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.MoneyField
import com.lucasrech.thebill.ui.common.MonthSelector
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.common.StatusLabel
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ExpensesRoute(screen: Screen.Expenses, app: AppGraph, nav: Navigator) {
    ExpensesContent(app, nav, standalone = true)
}

/** Uma despesa em um mês; [payment] nulo = ainda não paga. */
private data class ExpenseRow(
    val expense: Expense,
    val month: YearMonth,
    val dueDate: LocalDate,
    val payment: ExpensePayment?,
) {
    val key: String get() = "${expense.id}|$month"
    val amountCents: Long get() = payment?.amountCents ?: expense.amountCents
}

/** Ocorrências do mês, mais pagamentos do mês que a despesa editada já não gera. */
private fun monthRows(expenses: List<Expense>, payments: List<ExpensePayment>, month: YearMonth): List<ExpenseRow> =
    expenses.mapNotNull { expense ->
        val payment = payments.firstOrNull { it.expenseId == expense.id && it.month == month }
        val due = ExpenseSchedule.occurrences(expense, month).firstOrNull { it.first == month }?.second
            ?: payment?.paidDate
        due?.let { ExpenseRow(expense, month, it, payment) }
    }.sortedBy { it.dueDate }

private fun overdueRows(
    expenses: List<Expense>,
    payments: List<ExpensePayment>,
    today: LocalDate,
): List<ExpenseRow> {
    val paid = payments.map { it.expenseId to it.month }.toSet()
    val previous = YearMonth.from(today).minusMonths(1)
    return expenses.flatMap { expense ->
        ExpenseSchedule.occurrences(expense, previous)
            .filter { (month, _) -> expense.id to month !in paid }
            .map { (month, due) -> ExpenseRow(expense, month, due, null) }
    }.sortedBy { it.dueDate }
}

/** Lista por mês. Sem barra superior quando usada como aba do Caixa. */
@Composable
internal fun ExpensesContent(app: AppGraph, nav: Navigator, standalone: Boolean) {
    val today = LocalDate.now()
    val expenses = remember(nav.dataVersion) { app.expenses.expenses() }
    val payments = remember(nav.dataVersion) { app.expenses.payments() }
    var month by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var paying by rememberSaveable { mutableStateOf("") }
    var undoing by rememberSaveable { mutableStateOf("") }

    val rows = remember(expenses, payments, month) { monthRows(expenses, payments, month) }
    val overdue = remember(expenses, payments, month, today) {
        if (month == YearMonth.from(today)) overdueRows(expenses, payments, today) else emptyList()
    }
    val all = overdue + rows
    val newExpense = { nav.go(Screen.ExpenseEdit()) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (standalone) item { AppTopBar("Despesas", onBack = { nav.back() }) }
            item { MonthSelector(month) { month = it } }
            if (overdue.isNotEmpty()) {
                item { Heading("Atrasadas de meses anteriores") }
                items(overdue, key = { "late:${it.key}" }) { row ->
                    ExpenseCard(row, today, nav, { paying = row.key }, { undoing = row.key })
                }
                item { Heading("Neste mês") }
            }
            if (rows.isEmpty()) {
                item { EmptyState("Nenhuma despesa neste mês.") }
            } else {
                item { AmountSummary("Falta pagar no mês", rows.filter { it.payment == null }.sumOf { it.amountCents }) }
                items(rows, key = { it.key }) { row ->
                    ExpenseCard(row, today, nav, { paying = row.key }, { undoing = row.key })
                }
            }
        }
        if (standalone) {
            BottomActionBar { BigButton("Nova despesa", newExpense) }
        } else {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BigButton("Nova despesa", newExpense) }
        }
    }

    all.firstOrNull { it.key == paying }?.let { row ->
        PayDialog(
            row = row,
            onPay = {
                app.expenses.pay(it)
                paying = ""
                nav.dataChanged()
            },
            onDismiss = { paying = "" },
        )
    }
    all.firstOrNull { it.key == undoing }?.let { row ->
        ConfirmDialog(
            title = "Desfazer o pagamento de ${row.expense.description}?",
            message = "A despesa volta a ficar em aberto.",
            confirmLabel = "Desfazer",
            onConfirm = {
                app.expenses.unpay(row.expense.id, row.month)
                undoing = ""
                nav.dataChanged()
            },
            onDismiss = { undoing = "" },
        )
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun ExpenseCard(
    row: ExpenseRow,
    today: LocalDate,
    nav: Navigator,
    onPay: () -> Unit,
    onUndo: () -> Unit,
) {
    SectionCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = "Editar despesa", role = Role.Button) {
                    nav.go(Screen.ExpenseEdit(row.expense.id))
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AmountLine(row.expense.description, row.amountCents, strong = true)
            Text(
                (row.payment?.let { "Paga em ${it.paidDate.brazilian()}" } ?: "Vence ${row.dueDate.brazilian()}") +
                    if (row.expense.monthly) " · Repete todo mês" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when {
                row.payment != null -> StatusLabel("Paga", Tone.OK)
                row.dueDate < today -> StatusLabel("Atrasada", Tone.DANGER)
                else -> StatusLabel("A pagar", Tone.NEUTRAL)
            }
        }
        if (row.payment == null) SecondaryButton("Marcar como paga", onPay)
        else SecondaryButton("Desfazer pagamento", onUndo)
    }
}

/** Texto e valor lado a lado; em coluna com fonte grande. */
@Composable
internal fun AmountLine(label: String, cents: Long, strong: Boolean = false) {
    val style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
    if (com.lucasrech.thebill.ui.common.isLargeFont()) {
        Column(Modifier.fillMaxWidth()) {
            Text(label, style = style)
            Text(Money.format(cents), style = style)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f), style = style)
            Text(Money.format(cents), style = style)
        }
    }
}

@Composable
private fun PayDialog(row: ExpenseRow, onPay: (ExpensePayment) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable(row.key) { mutableStateOf(Money.plain(row.expense.amountCents)) }
    var date by rememberSaveable(row.key) {
        mutableStateOf(CashFlow.suggestedPaymentDate(row.dueDate, LocalDate.now()))
    }
    var error by rememberSaveable(row.key) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pagar ${row.expense.description}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MoneyField("Valor pago", text, { text = it; error = "" })
                DateField("Pago em", date) { date = it; error = "" }
                if (error.isNotEmpty()) ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = Money.parse(text)
                when {
                    cents == null || cents == 0L -> error = "Digite um valor, como 25,90."
                    date > LocalDate.now() -> error = "Escolha hoje ou um dia anterior."
                    else -> onPay(ExpensePayment(row.expense.id, row.month, date, cents))
                }
            }) { Text("Marcar como paga") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
