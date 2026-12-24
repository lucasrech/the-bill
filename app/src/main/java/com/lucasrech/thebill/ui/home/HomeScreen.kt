package com.lucasrech.thebill.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lucasrech.thebill.data.repository.Repository
import com.lucasrech.thebill.ui.cards.CardForm
import com.lucasrech.thebill.ui.cards.CardList
import com.lucasrech.thebill.ui.purchases.PurchaseDetail
import com.lucasrech.thebill.ui.purchases.PurchaseForm
import com.lucasrech.thebill.ui.purchases.PurchaseList

private const val NONE = -1L
private const val NEW = 0L

@Composable
fun HomeScreen(repository: Repository) {
    var cards by remember { mutableStateOf(repository.cards()) }
    var purchases by remember { mutableStateOf(repository.purchases()) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var open by rememberSaveable { mutableStateOf(NONE) }

    fun close() { open = NONE }
    fun reload() {
        cards = repository.cards()
        purchases = repository.purchases()
    }

    BackHandler(enabled = open != NONE) { close() }

    Scaffold(
        bottomBar = {
            if (open == NONE) {
                NavigationBar {
                    NavigationBarItem(tab == 0, { tab = 0 }, icon = { Text("🛒") }, label = { Text("Compras") })
                    NavigationBarItem(tab == 1, { tab = 1 }, icon = { Text("💳") }, label = { Text("Cartões") })
                }
            }
        },
        floatingActionButton = {
            if (open == NONE && (tab == 1 || cards.isNotEmpty())) {
                ExtendedFloatingActionButton(onClick = { open = NEW }) {
                    Text(if (tab == 0) "Nova compra" else "Novo cartão")
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            when {
                tab == 0 && open == NONE -> PurchaseList(purchases, cards) { open = it.id }
                tab == 0 && open == NEW -> PurchaseForm(
                    cards = cards,
                    onSave = { repository.addPurchase(it); reload(); close() },
                    onClose = ::close,
                )
                tab == 0 -> purchases.firstOrNull { it.id == open }?.let { purchase ->
                    PurchaseDetail(
                        purchase = purchase,
                        cardName = cards.firstOrNull { it.id == purchase.cardId }?.nickname.orEmpty(),
                        onDelete = { repository.deletePurchase(purchase.id); reload(); close() },
                        onClose = ::close,
                    )
                }
                open == NONE -> CardList(cards) { open = it.id }
                else -> CardForm(
                    card = cards.firstOrNull { it.id == open },
                    onSave = { repository.saveCard(it); reload(); close() },
                    onDelete = { id ->
                        repository.deleteCard(id).also { deleted -> if (deleted) { reload(); close() } }
                    },
                    onClose = ::close,
                )
            }
        }
    }
}
