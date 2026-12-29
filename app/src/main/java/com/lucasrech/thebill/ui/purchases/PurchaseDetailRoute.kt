package com.lucasrech.thebill.ui.purchases

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.usecase.PaymentChange
import com.lucasrech.thebill.domain.usecase.PaymentImpact
import com.lucasrech.thebill.ui.cards.RouteScaffold
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DangerTextButton
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen

@Composable
fun PurchaseDetailRoute(screen: Screen.PurchaseDetail, app: AppGraph, nav: Navigator) {
    val purchases = remember(screen, nav.dataVersion) { app.purchases.purchases() }
    val payments = remember(screen, nav.dataVersion) { app.invoices.payments() }
    val purchase = purchases.firstOrNull { it.id == screen.id }
    val cards = remember(screen, nav.dataVersion) { app.cards.cards() }
    var deleting by rememberSaveable { mutableStateOf(false) }

    RouteScaffold {
        FormColumn(purchase?.supplier ?: "Compra", onBack = { nav.back() }) {
            if (purchase == null) {
                EmptyState("Esta compra não existe mais.")
                return@FormColumn
            }
            val other = purchase.cardId == OTHER_PAYMENT_ID
            val card = cards.firstOrNull { it.id == purchase.cardId }?.nickname.orEmpty()
            AmountSummary("Total", purchase.totalCents)
            Text(
                (if (other) "Outro pagamento" else "Cartão $card") + " · ${purchase.date.brazilian()}",
                style = MaterialTheme.typography.bodyLarge)

            SectionTitle("Produtos")
            purchase.items.forEach {
                ItemCard(
                    title = it.name,
                    subtitle = "${Quantity.format(it.quantity, it.unit)} × ${Money.format(it.unitCostCents)}",
                    trailing = Money.format(it.totalCents),
                )
            }

            if (!other) {
                SectionTitle("Parcelas")
                purchase.installments.forEach {
                    ItemCard(
                        title = "Parcela ${it.number} de ${purchase.installments.size}",
                        subtitle = "Fatura de ${it.invoice.brazilian()} · vence ${it.dueDate.brazilian()}",
                        trailing = Money.format(it.amountCents),
                    )
                }
            }

            SecondaryButton("Editar compra") { nav.go(Screen.PurchaseEdit(purchase.id)) }
            DangerTextButton("Excluir compra") { deleting = true }
        }
    }

    if (deleting && purchase != null) {
        val changes = PaymentImpact.changes(purchases, purchases.filter { it.id != purchase.id }, payments)
        fun delete(paymentChanges: List<PaymentChange>) {
            deleting = false
            app.purchases.deletePurchase(purchase.id, paymentChanges)
            nav.dataChanged()
            nav.back()
        }
        if (changes.isEmpty()) {
            val count = purchase.installments.size
            val parts = when {
                purchase.cardId == OTHER_PAYMENT_ID -> "O valor volta para o saldo."
                count == 1 -> "A parcela também será excluída."
                else -> "As $count parcelas também serão excluídas."
            }
            ConfirmDialog(
                title = "Excluir a compra de ${purchase.supplier}?",
                message = "$parts Os produtos saem do estoque.",
                onConfirm = { delete(emptyList()) },
                onDismiss = { deleting = false },
            )
        } else {
            PaidPurchaseDialog(
                cents = PaymentImpact.removedCents(changes, payments),
                onKeep = { delete(emptyList()) },
                onUndo = { delete(changes) },
                onDismiss = { deleting = false },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}
