package com.lucasrech.thebill.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.FormColumn

@Composable
fun CardList(cards: List<Card>, onOpen: (Card) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text("Cartões", style = MaterialTheme.typography.headlineMedium) }
        if (cards.isEmpty()) item { Text("Nenhum cartão. Toque em “Novo cartão” para começar.") }
        items(cards, key = { it.id }) { card ->
            MaterialCard(onClick = { onOpen(card) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(card.nickname, style = MaterialTheme.typography.titleLarge)
                    Text("Fecha dia ${card.closingDay} · vence dia ${card.dueDay}")
                    Text("Limite ${Money.format(card.limitCents)}")
                }
            }
        }
    }
}

@Composable
fun CardForm(card: Card?, onSave: (Card) -> Unit, onDelete: (Long) -> Boolean, onClose: () -> Unit) {
    var nickname by rememberSaveable { mutableStateOf(card?.nickname.orEmpty()) }
    var closing by rememberSaveable { mutableStateOf(card?.closingDay?.toString().orEmpty()) }
    var due by rememberSaveable { mutableStateOf(card?.dueDay?.toString().orEmpty()) }
    var limit by rememberSaveable {
        mutableStateOf(card?.let { Money.format(it.limitCents).removePrefix("R$ ") }.orEmpty())
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var confirming by rememberSaveable { mutableStateOf(false) }

    FormColumn(if (card == null) "Novo cartão" else "Editar cartão") {
        Field("Apelido (não digite o número do cartão)", nickname, { nickname = it })
        Field("Dia do fechamento", closing, { closing = it }, KeyboardType.Number)
        Field("Dia do vencimento", due, { due = it }, KeyboardType.Number)
        Field("Limite (R$)", limit, { limit = it }, KeyboardType.Decimal)
        if (card != null) Text("Mudar os dias vale só para compras novas.")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        BigButton("Salvar") {
            val closingDay = closing.toIntOrNull()
            val dueDay = due.toIntOrNull()
            val limitCents = Money.parse(limit)
            error = when {
                nickname.isBlank() -> "Informe um apelido."
                closingDay == null || closingDay !in 1..31 -> "Fechamento deve ser um dia de 1 a 31."
                dueDay == null || dueDay !in 1..31 -> "Vencimento deve ser um dia de 1 a 31."
                closingDay == dueDay -> "Fechamento e vencimento não podem ser no mesmo dia."
                limitCents == null -> "Informe o limite."
                else -> {
                    onSave(Card(card?.id ?: 0, nickname.trim(), closingDay, dueDay, limitCents))
                    null
                }
            }
        }
        TextButton(onClick = onClose) { Text("Voltar") }
        if (card != null) TextButton(onClick = { confirming = true }) { Text("Excluir cartão") }
    }

    if (confirming && card != null) {
        ConfirmDialog(
            message = "Excluir o cartão ${card.nickname}?",
            onConfirm = {
                confirming = false
                if (!onDelete(card.id)) error = "Este cartão tem compras. Exclua as compras antes."
            },
            onDismiss = { confirming = false },
        )
    }
}
