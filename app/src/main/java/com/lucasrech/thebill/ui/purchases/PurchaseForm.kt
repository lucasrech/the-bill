package com.lucasrech.thebill.ui.purchases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.PurchaseItem
import com.lucasrech.thebill.domain.usecase.InvoiceCalculator
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.brazilian
import java.time.LocalDate

private data class ItemDraft(val name: String = "", val quantity: String = "1", val cost: String = "") {
    fun toItem(): PurchaseItem? {
        val amount = quantity.toIntOrNull()?.takeIf { it in 1..1_000_000 } ?: return null
        val unit = Money.parse(cost) ?: return null
        return if (name.isBlank()) null else PurchaseItem(name.trim(), amount, unit)
    }
}

private val draftsSaver = listSaver<List<ItemDraft>, String>(
    save = { drafts -> drafts.flatMap { listOf(it.name, it.quantity, it.cost) } },
    restore = { values -> values.chunked(3).map { ItemDraft(it[0], it[1], it[2]) } },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseForm(cards: List<Card>, onSave: (Purchase) -> Unit, onClose: () -> Unit) {
    var cardId by rememberSaveable { mutableStateOf(cards.first().id) }
    var epochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var supplier by rememberSaveable { mutableStateOf("") }
    var drafts by rememberSaveable(stateSaver = draftsSaver) { mutableStateOf(listOf(ItemDraft())) }
    var charged by rememberSaveable { mutableStateOf("") }
    var count by rememberSaveable { mutableStateOf("1") }
    var shift by rememberSaveable { mutableStateOf(0) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val card = cards.firstOrNull { it.id == cardId } ?: cards.first()
    val date = LocalDate.ofEpochDay(epochDay)
    val items = drafts.map { it.toItem() }
    val itemsTotal = items.filterNotNull().sumOf { it.totalCents }
    val total = if (charged.isBlank()) itemsTotal else Money.parse(charged) ?: 0L
    val installmentCount = count.toIntOrNull()?.takeIf { it in 1..InvoiceCalculator.MAX_INSTALLMENTS }
    val firstInvoice = InvoiceCalculator.firstInvoice(card, date).plusMonths(shift.toLong())
    val installments =
        if (installmentCount != null && total >= installmentCount) {
            InvoiceCalculator.installments(card, total, installmentCount, firstInvoice)
        } else {
            emptyList()
        }

    fun update(index: Int, draft: ItemDraft) {
        drafts = drafts.mapIndexed { i, old -> if (i == index) draft else old }
    }

    FormColumn("Nova compra") {
        Text("Cartão", style = MaterialTheme.typography.titleMedium)
        CardPicker(cards, card.id) { cardId = it; shift = 0 }
        OutlinedButton(onClick = { pickingDate = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Data: ${date.brazilian()}")
        }
        Field("Fornecedor", supplier, { supplier = it })

        drafts.forEachIndexed { index, draft ->
            HorizontalDivider()
            Field("Produto ${index + 1}", draft.name, { update(index, draft.copy(name = it)) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Qtd.", draft.quantity, { update(index, draft.copy(quantity = it)) },
                    KeyboardType.Number, Modifier.weight(1f))
                Field("Custo un. (R$)", draft.cost, { update(index, draft.copy(cost = it)) },
                    KeyboardType.Decimal, Modifier.weight(2f))
            }
            if (drafts.size > 1) {
                TextButton(onClick = { drafts = drafts.filterIndexed { i, _ -> i != index } }) {
                    Text("Remover produto")
                }
            }
        }
        OutlinedButton(onClick = { drafts = drafts + ItemDraft() }, modifier = Modifier.fillMaxWidth()) {
            Text("Adicionar produto")
        }

        HorizontalDivider()
        Text("Soma dos produtos: ${Money.format(itemsTotal)}")
        Field("Total no cartão, se for diferente (juros, desconto)", charged, { charged = it }, KeyboardType.Decimal)
        Field("Número de parcelas", count, { count = it }, KeyboardType.Number)

        if (installments.isNotEmpty()) {
            Text("1ª fatura: ${firstInvoice.brazilian()}", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { shift-- }, enabled = shift > -1) { Text("Mês anterior") }
                OutlinedButton(onClick = { shift++ }, enabled = shift < 2) { Text("Mês seguinte") }
            }
            Text("${installments.size}x, a primeira de ${Money.format(installments.first().amountCents)}, " +
                "vencendo em ${installments.first().dueDate.brazilian()}")
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        BigButton("Salvar compra") {
            error = when {
                supplier.isBlank() -> "Informe o fornecedor."
                items.any { it == null } -> "Preencha nome, quantidade e custo de todos os produtos."
                installmentCount == null -> "Parcelas: de 1 a ${InvoiceCalculator.MAX_INSTALLMENTS}."
                installments.isEmpty() -> "Confira o total da compra."
                else -> {
                    onSave(Purchase(0, card.id, date, supplier.trim(), total, items.filterNotNull(), installments))
                    null
                }
            }
        }
        TextButton(onClick = onClose) { Text("Cancelar") }
    }

    if (pickingDate) {
        // O seletor trabalha em UTC; um dia tem 86.400.000 ms.
        val state = rememberDatePickerState(initialSelectedDateMillis = epochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { epochDay = Math.floorDiv(it, 86_400_000L) }
                    shift = 0
                    pickingDate = false
                }) { Text("OK") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}
