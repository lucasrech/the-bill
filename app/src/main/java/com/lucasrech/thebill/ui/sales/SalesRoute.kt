package com.lucasrech.thebill.ui.sales

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.model.Receivable
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.usecase.ProductName
import com.lucasrech.thebill.ui.common.AlertBanner
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.common.StatusLabel
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import com.lucasrech.thebill.ui.stock.ListWithAction
import com.lucasrech.thebill.ui.stock.SectionTitle
import java.time.LocalDate

private data class Debt(val sale: Sale, val part: Receivable)

@Composable
fun SalesRoute(screen: Screen.Sales, app: AppGraph, nav: Navigator) {
    val sales = remember(nav.dataVersion) { app.sales.sales() }
    var filter by rememberSaveable { mutableStateOf(0) }
    var receivingSale by rememberSaveable { mutableStateOf<Long?>(null) }
    var receivingNumber by rememberSaveable { mutableStateOf(0) }
    var justId by remember(nav.dataVersion) { mutableStateOf(JustSold.id) }
    DisposableEffect(Unit) { onDispose { JustSold.id = null } }

    val today = LocalDate.now()
    val todaySales = sales.filter { it.date == today }
    val byDay = sales.groupBy { it.date }
    val debts = sales.filter { it.method == PaymentMethod.STORE_CREDIT }
        .flatMap { sale -> sale.receivables.filter { it.receivedDate == null }.map { Debt(sale, it) } }
        .sortedBy { it.part.dueDate }
    val byCustomer = debts.groupBy { ProductName.key(it.sale.customer) }.values.toList()

    ListWithAction("Vendas", "Nova venda", { nav.go(Screen.SaleNew) }) {
        val just = sales.firstOrNull { it.id == justId }
        if (just != null) {
            item {
                SectionCard {
                    AlertBanner("Venda de ${Money.format(just.totalCents)} registrada", Tone.OK)
                    SecondaryButton("Desfazer esta venda") {
                        app.sales.deleteSale(just.id)
                        JustSold.id = null
                        justId = null
                        nav.dataChanged()
                    }
                }
            }
        }
        if (sales.isEmpty()) {
            item { EmptyState("Nenhuma venda ainda.") }
        } else {
            item {
                val count = if (todaySales.size == 1) "1 venda" else "${todaySales.size} vendas"
                AmountSummary("Hoje · $count", todaySales.sumOf { it.totalCents })
            }
            // Fiado não é mais oferecido; a aba só existe enquanto houver venda antiga a receber.
            if (debts.isNotEmpty()) {
                item { ChoiceChips(listOf("Vendas", "Fiado a receber"), filter) { filter = it } }
            }

            if (filter == 0 || debts.isEmpty()) {
                byDay.forEach { (date, ofDay) ->
                    item(key = "day-$date") {
                        SectionTitle(if (date == today) "Hoje" else date.brazilian())
                    }
                    items(ofDay, key = { "sale-${it.id}" }) { sale ->
                        SaleRow(sale) { nav.go(Screen.SaleDetail(sale.id)) }
                    }
                }
            } else {
                byCustomer.forEach { owed ->
                    val name = owed.first().sale.customer
                    item(key = "customer-${ProductName.key(name)}") {
                        SectionTitle("$name deve ${Money.format(owed.sumOf { it.part.amountCents })}")
                    }
                    items(owed, key = { "debt-${it.sale.id}-${it.part.number}" }) { debt ->
                        val late = debt.part.dueDate < today
                        SectionCard {
                            Text("${Money.format(debt.part.amountCents)} · vence ${debt.part.dueDate.brazilian()}")
                            Text("Venda de ${debt.sale.date.brazilian()}")
                            if (late) StatusLabel("Vencido desde ${debt.part.dueDate.brazilian()}", Tone.DANGER)
                            SecondaryButton("Receber ${Money.format(debt.part.amountCents)}") {
                                receivingSale = debt.sale.id
                                receivingNumber = debt.part.number
                            }
                            SecondaryButton("Ver venda") { nav.go(Screen.SaleDetail(debt.sale.id)) }
                        }
                    }
                }
            }
        }
    }

    val receiving = debts.firstOrNull { it.sale.id == receivingSale && it.part.number == receivingNumber }
    if (receiving != null) {
        ConfirmDialog(
            message = "Receber ${Money.format(receiving.part.amountCents)} de ${receiving.sale.customer} hoje?",
            onConfirm = {
                receivingSale = null
                app.sales.setReceived(receiving.sale.id, receiving.part.number, today)
                nav.dataChanged()
            },
            onDismiss = { receivingSale = null },
            confirmLabel = "Receber",
        )
    }
}

@Composable
private fun SaleRow(sale: Sale, onClick: () -> Unit) {
    val products = sale.items.joinToString(", ") { "${Quantity.format(it.quantity, it.unit)} ${it.name}" }
    val customer = if (sale.customer.isBlank()) "" else " · ${sale.customer}"
    val pending = sale.method == PaymentMethod.STORE_CREDIT && sale.receivables.any { it.receivedDate == null }
    ItemCard(
        title = sale.method.label + customer,
        subtitle = products,
        trailing = Money.format(sale.totalCents),
        badge = if (pending) "A receber" else null,
        badgeTone = Tone.WARNING,
        spoken = "Venda de ${Money.format(sale.totalCents)}, ${sale.method.label}$customer, " +
            "${sale.date.spoken()}, $products" + if (pending) ", a receber" else "",
        onClick = onClick,
    )
}
