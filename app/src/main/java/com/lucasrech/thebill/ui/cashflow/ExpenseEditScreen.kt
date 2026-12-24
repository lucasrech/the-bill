package com.lucasrech.thebill.ui.cashflow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Expense
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.repository.ExpenseRepository
import com.lucasrech.thebill.domain.usecase.ExpenseSchedule
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DangerTextButton
import com.lucasrech.thebill.ui.common.DateField
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.MoneyField
import com.lucasrech.thebill.ui.common.MonthSelector
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth

private val shortcuts = listOf("Aluguel", "Luz", "Água", "Internet", "Salário")

@Composable
fun ExpenseEditRoute(screen: Screen.ExpenseEdit, app: AppGraph, nav: Navigator) {
    val original = remember(screen.id) { app.expenses.expenses().firstOrNull { it.id == screen.id } }
    if (screen.id != 0L && original == null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            AppTopBar("Despesa", onBack = { nav.back() })
            EmptyState("Esta despesa não existe mais.", "Voltar", { nav.back() })
        }
        return
    }

    val initialDescription = original?.description.orEmpty()
    val initialAmount = original?.let { Money.plain(it.amountCents) }.orEmpty()

    var description by rememberSaveable(screen.id) { mutableStateOf(initialDescription) }
    var amount by rememberSaveable(screen.id) { mutableStateOf(initialAmount) }
    var date by rememberSaveable(screen.id) { mutableStateOf(original?.firstDate ?: LocalDate.now()) }
    var monthly by rememberSaveable(screen.id) { mutableStateOf(original?.monthly ?: false) }
    var hasEnd by rememberSaveable(screen.id) { mutableStateOf(original?.endMonth != null) }
    var end by rememberSaveable(screen.id) {
        mutableStateOf(original?.endMonth ?: YearMonth.now().plusMonths(11))
    }
    var onlyForward by rememberSaveable(screen.id) { mutableStateOf(true) }
    var from by rememberSaveable(screen.id) { mutableStateOf(YearMonth.now()) }

    var descriptionError by rememberSaveable { mutableStateOf<String?>(null) }
    var amountError by rememberSaveable { mutableStateOf<String?>(null) }
    var formError by rememberSaveable { mutableStateOf("") }
    var discarding by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    val dirty = description != initialDescription || amount != initialAmount ||
        (original != null && date != original.firstDate) || monthly != (original?.monthly ?: false) ||
        hasEnd != (original?.endMonth != null) || (hasEnd && original?.endMonth != null && end != original.endMonth)
    fun goBack() {
        if (dirty) discarding = true else nav.back()
    }
    BackHandler(enabled = dirty) { discarding = true }

    // Mudança de nome, valor ou dia em despesa mensal: pode valer só de um mês em diante.
    val canSplit = original != null && original.monthly && monthly &&
        YearMonth.from(date) == YearMonth.from(original.firstDate) &&
        (description.trim() != original.description || Money.parse(amount) != original.amountCents ||
            date != original.firstDate)

    fun save() {
        val cents = Money.parse(amount)
        val endMonth = if (monthly && hasEnd) end else null
        val split = canSplit && onlyForward && original != null && from > YearMonth.from(original.firstDate)
        descriptionError = if (description.isBlank()) "Diga o que é esta despesa." else null
        amountError = if (cents == null || cents == 0L) "Digite um valor, como 25,90." else null
        formError = when {
            endMonth != null && endMonth < YearMonth.from(date) -> "O último mês não pode ser antes do primeiro."
            split && endMonth != null && endMonth < from -> "O último mês não pode ser antes do início da mudança."
            split && original?.endMonth?.let { from > it } == true -> "A despesa já terminou antes desse mês."
            else -> ""
        }
        if (descriptionError != null || amountError != null || formError.isNotEmpty() || cents == null) return

        val expense = Expense(original?.id ?: 0, description.trim(), cents, date, monthly, endMonth)
        try {
            if (split && original != null) saveFrom(app.expenses, original, expense, from)
            else saveAll(app.expenses, original, expense)
        } catch (e: Exception) {
            formError = "Não foi possível salvar. Tente de novo."
            return
        }
        nav.dataChanged()
        nav.back()
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppTopBar(if (original == null) "Nova despesa" else "Editar despesa", onBack = ::goBack)
            ChoiceChips(shortcuts, shortcuts.indexOf(description)) {
                description = shortcuts[it]
                descriptionError = null
            }
            Field(
                "Descrição", description, { description = it; descriptionError = null },
                errorText = descriptionError,
            )
            MoneyField(
                "Valor", amount, { amount = it; amountError = null },
                errorText = amountError, imeAction = ImeAction.Done,
            )
            DateField(if (monthly) "Primeiro vencimento" else "Vencimento", date) { date = it }
            SwitchRow("Repetir todo mês", monthly) { monthly = it }
            if (monthly) {
                SwitchRow("Tem último mês", hasEnd) { hasEnd = it }
                if (hasEnd) {
                    Text("Último mês")
                    MonthSelector(end) { end = it }
                }
            }
            if (canSplit) {
                Text("Aplicar a mudança")
                ChoiceChips(listOf("A partir de um mês", "Em todos os meses"), if (onlyForward) 0 else 1) {
                    onlyForward = it == 0
                }
                if (onlyForward) MonthSelector(from) { from = it }
            }
            if (formError.isNotEmpty()) ErrorText(formError)
            if (original != null) DangerTextButton("Excluir despesa") { deleting = true }
        }
        BottomActionBar { BigButton("Salvar despesa", ::save) }
    }

    if (discarding) {
        ConfirmDialog(
            message = "Descartar o que foi digitado?",
            confirmLabel = "Descartar",
            onConfirm = { discarding = false; nav.back() },
            onDismiss = { discarding = false },
        )
    }
    if (deleting && original != null) {
        ConfirmDialog(
            title = "Excluir a despesa ${original.description}?",
            message = if (original.monthly) {
                "Todos os meses e pagamentos registrados serão apagados. " +
                    "Para só parar de repetir, cancele e marque o último mês."
            } else {
                "O pagamento registrado também será apagado."
            },
            onConfirm = {
                deleting = false
                app.expenses.delete(original.id)
                nav.dataChanged()
                nav.back()
            },
            onDismiss = { deleting = false },
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Grava a despesa inteira. Em despesa única que mudou de mês, o pagamento acompanha. */
private fun saveAll(repository: ExpenseRepository, original: Expense?, expense: Expense) {
    repository.save(expense)
    if (original == null || original.monthly || expense.monthly) return
    val oldMonth = YearMonth.from(original.firstDate)
    val newMonth = YearMonth.from(expense.firstDate)
    if (oldMonth == newMonth) return
    repository.payments()
        .firstOrNull { it.expenseId == original.id && it.month == oldMonth }
        ?.let {
            repository.pay(it.copy(month = newMonth))
            repository.unpay(original.id, oldMonth)
        }
}

/** "Esta e as próximas": encerra a antiga antes de [from] e cria outra, levando os pagamentos de lá em diante. */
private fun saveFrom(repository: ExpenseRepository, original: Expense, changed: Expense, from: YearMonth) {
    val payments = repository.payments().filter { it.expenseId == original.id && it.month >= from }
    ExpenseSchedule.startingAt(changed, from).forEach { part ->
        repository.save(part)
        // ids são crescentes (AUTOINCREMENT): o maior é o recém-criado.
        val newId = repository.expenses().maxOf { it.id }
        val first = YearMonth.from(part.firstDate)
        payments.filter { if (part.monthly) it.month >= first else it.month == first }.forEach {
            repository.pay(it.copy(expenseId = newId))
            repository.unpay(original.id, it.month)
        }
    }
    repository.save(original.copy(endMonth = from.minusMonths(1)))
}
