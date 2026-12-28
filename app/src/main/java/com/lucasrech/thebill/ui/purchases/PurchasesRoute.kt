package com.lucasrech.thebill.ui.purchases

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.ui.cards.ListScaffold
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.ScreenList
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ptBr = Locale.forLanguageTag("pt-BR")
private val spokenDate = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ptBr)

@Composable
fun PurchasesRoute(screen: Screen.Purchases, app: AppGraph, nav: Navigator) {
    val cards = remember(screen, nav.dataVersion) { app.cards.cards() }
    val purchases = remember(screen, nav.dataVersion) { app.purchases.purchases() }
    val names = cards.associate { it.id to it.nickname }
    val months = purchases.groupBy { YearMonth.from(it.date) }
    val add = { nav.go(Screen.PurchaseEdit()) }

    ListScaffold(if (purchases.isEmpty()) null else "Nova compra", add) {
        ScreenList("Compras") {
            if (purchases.isEmpty()) {
                item { EmptyState("Nenhuma compra registrada.", "Nova compra", add) }
            }
            months.forEach { (month, list) ->
                item(key = month.toString()) {
                    Text(
                        month.brazilian().replaceFirstChar { it.titlecase(ptBr) },
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(list, key = { it.id }) { purchase ->
                    val other = purchase.cardId == OTHER_PAYMENT_ID
                    val card = if (other) "Outros" else names[purchase.cardId].orEmpty()
                    val count = purchase.installments.size
                    val total = Money.format(purchase.totalCents)
                    ItemCard(
                        title = purchase.supplier,
                        subtitle = "${purchase.date.brazilian()} · $card" + if (other) "" else " · ${count}x",
                        trailing = total,
                        spoken = "${purchase.supplier}, ${purchase.date.format(spokenDate)}, " +
                            if (other) "outro pagamento, $total"
                            else "cartão $card, $total em $count ${if (count == 1) "vez" else "vezes"}",
                        onClick = { nav.go(Screen.PurchaseDetail(purchase.id)) },
                    )
                }
            }
        }
    }
}
