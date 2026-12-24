package com.lucasrech.thebill.ui.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ScreenList
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen

@Composable
fun CardsRoute(screen: Screen.Cards, app: AppGraph, nav: Navigator) {
    val cards = remember(screen, nav.dataVersion) { app.cards.cards() }
    val invoices = remember(screen, nav.dataVersion) {
        Invoices.build(app.purchases.purchases(), app.invoices.payments())
    }
    val add = { nav.go(Screen.CardEdit()) }

    ListScaffold(if (cards.isEmpty()) null else "Novo cartão", add) {
        ScreenList("Cartões", onBack = { nav.back() }) {
            if (cards.isEmpty()) {
                item {
                    EmptyState(
                        "Nenhum cartão ainda. Cadastre com um apelido; não pedimos o número.",
                        "Novo cartão",
                        add,
                    )
                }
            }
            items(cards, key = { it.id }) { card ->
                CardRow(card, Invoices.availableLimit(card, invoices)) { nav.go(Screen.CardEdit(card.id)) }
            }
        }
    }
}

@Composable
private fun CardRow(card: Card, availableCents: Long, onClick: () -> Unit) {
    MaterialCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(card.nickname, style = MaterialTheme.typography.titleMedium)
            Text(
                "Fecha dia ${card.closingDay} · Vence dia ${card.dueDay}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Disponível ${Money.format(availableCents)} de ${Money.format(card.limitCents)}",
                style = MaterialTheme.typography.bodyLarge,
            )
            if (card.limitCents > 0) {
                // Parte usada do limite; o texto acima já diz tudo ao TalkBack.
                val used = ((card.limitCents - availableCents).toFloat() / card.limitCents).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { used },
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                )
            }
        }
    }
}
