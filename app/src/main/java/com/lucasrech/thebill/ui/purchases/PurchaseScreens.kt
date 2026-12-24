package com.lucasrech.thebill.ui.purchases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.brazilian

@Composable
fun PurchaseList(purchases: List<Purchase>, cards: List<Card>, onOpen: (Purchase) -> Unit) {
    val names = cards.associate { it.id to it.nickname }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text("Compras", style = MaterialTheme.typography.headlineMedium) }
        if (cards.isEmpty()) item { Text("Cadastre um cartão na aba Cartões antes da primeira compra.") }
        else if (purchases.isEmpty()) item { Text("Nenhuma compra registrada.") }
        items(purchases, key = { it.id }) { purchase ->
            MaterialCard(onClick = { onOpen(purchase) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(purchase.supplier, style = MaterialTheme.typography.titleLarge)
                    Text("${purchase.date.brazilian()} · ${names[purchase.cardId].orEmpty()}")
                    Text("${Money.format(purchase.totalCents)} em ${purchase.installments.size}x")
                }
            }
        }
    }
}

@Composable
fun PurchaseDetail(purchase: Purchase, cardName: String, onDelete: () -> Unit, onClose: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    FormColumn(purchase.supplier) {
        Text("${purchase.date.brazilian()} · $cardName")
        Text(Money.format(purchase.totalCents), style = MaterialTheme.typography.headlineSmall)
        Text("Itens", style = MaterialTheme.typography.titleMedium)
        purchase.items.forEach {
            Text("${it.quantity} × ${it.name} (${Money.format(it.unitCostCents)}) = ${Money.format(it.totalCents)}")
        }
        HorizontalDivider()
        Text("Parcelas", style = MaterialTheme.typography.titleMedium)
        purchase.installments.forEach {
            Text("${it.number}ª · ${it.invoice.brazilian()} · vence ${it.dueDate.brazilian()} · ${Money.format(it.amountCents)}")
        }
        OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
        TextButton(onClick = { confirming = true }) { Text("Excluir compra") }
    }
    if (confirming) {
        ConfirmDialog(
            message = "Excluir esta compra e todas as parcelas?",
            onConfirm = { confirming = false; onDelete() },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
internal fun CardPicker(cards: List<Card>, selected: Long, onSelect: (Long) -> Unit) {
    Column {
        cards.forEach { card ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = card.id == selected,
                    onClick = { onSelect(card.id) },
                    label = { Text("${card.nickname} (fecha ${card.closingDay}, vence ${card.dueDay})") },
                )
            }
        }
    }
}
