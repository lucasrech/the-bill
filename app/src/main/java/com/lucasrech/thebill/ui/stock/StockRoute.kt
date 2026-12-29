package com.lucasrech.thebill.ui.stock

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.usecase.ProductName
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen

@Composable
fun StockRoute(screen: Screen.Stock, app: AppGraph, nav: Navigator) {
    val levels = remember(nav.dataVersion) { app.stock.levels() }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(0) }
    val key = ProductName.key(query)
    val shown = levels.filter {
        (filter == 0 || it.low) && ProductName.key(it.product.name).contains(key)
    }

    ListWithAction("Produtos", "Novo produto", { nav.go(Screen.ProductEdit()) }, onBack = { nav.back() }) {
        if (levels.isEmpty()) {
            item {
                EmptyState("Nenhum produto. Eles entram sozinhos quando você registra uma compra.")
            }
        } else {
            item { Field("Buscar produto", query, { query = it }) }
            item { ChoiceChips(listOf("Todos", "Estoque baixo"), filter) { filter = it } }
            if (shown.isEmpty()) {
                item {
                    if (key.isEmpty()) EmptyState("Nenhum produto com estoque baixo.")
                    else EmptyState("Nada encontrado para “$query”.", "Limpar busca") { query = "" }
                }
            }
            items(shown, key = { it.product.id }) { level ->
                val product = level.product
                val badge = when {
                    level.quantity <= 0 -> "Sem estoque"
                    level.low -> "Estoque baixo"
                    else -> null
                }
                ItemCard(
                    title = product.name,
                    subtitle = Quantity.format(level.quantity, product.unit),
                    trailing = if (product.priceCents > 0) Money.format(product.priceCents) else "Definir preço",
                    badge = badge,
                    badgeTone = if (level.quantity <= 0) Tone.DANGER else Tone.WARNING,
                    onClick = { nav.go(Screen.ProductEdit(product.id)) },
                )
            }
        }
    }
}
