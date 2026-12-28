package com.lucasrech.thebill.ui.invoices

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
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.ui.cards.RouteScaffold
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.DateField
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.StatusLabel
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun InvoiceDetailRoute(screen: Screen.InvoiceDetail, app: AppGraph, nav: Navigator) {
    val month = YearMonth.parse(screen.month)
    val card = remember(screen, nav.dataVersion) { app.cards.cards().firstOrNull { it.id == screen.cardId } }
    val purchases = remember(screen, nav.dataVersion) { app.purchases.purchases() }
    val payments = remember(screen, nav.dataVersion) { app.invoices.payments() }
    val alertDays = remember(screen, nav.dataVersion) { app.settings.settings().alertDays }
    val invoice = Invoices.build(purchases, payments)
        .firstOrNull { it.cardId == screen.cardId && it.month == month }
    val ofInvoice = payments.filter { it.cardId == screen.cardId && it.invoice == month }
    val today = LocalDate.now()

    // null = usar a data sugerida.
    var chosenDay by rememberSaveable { mutableStateOf<Long?>(null) }

    fun undo(paymentId: Long) {
        app.invoices.unpay(paymentId)
        nav.dataChanged()
    }

    RouteScaffold {
        FormColumn("Fatura ${card?.nickname.orEmpty()}", onBack = { nav.back() }) {
            Text(
                month.brazilian().replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
            )
            if (invoice == null) {
                EmptyState("Nenhuma parcela nesta fatura.")
                Payments(ofInvoice) { undo(it) }
                return@FormColumn
            }

            val (status, tone) = invoiceStatus(invoice, card, today, alertDays)
            AmountSummary("Total da fatura", invoice.totalCents)
            Text("Vence ${invoice.dueDate.brazilian()}", style = MaterialTheme.typography.bodyLarge)
            StatusLabel(status, tone)

            // Compra lançada depois do pagamento: mostra a diferença.
            if (ofInvoice.isNotEmpty() && invoice.openCents > 0) {
                Text("Falta pagar ${Money.format(invoice.openCents)}", style = MaterialTheme.typography.titleMedium)
            }
            if (invoice.openCents > 0) {
                val date = chosenDay?.let { LocalDate.ofEpochDay(it) }
                    ?: CashFlow.suggestedPaymentDate(invoice.dueDate, today)
                DateField("Data do pagamento", date) { chosenDay = it.toEpochDay() }
                BigButton("Marcar como paga") {
                    app.invoices.pay(InvoicePayment(screen.cardId, month, date, invoice.openCents))
                    chosenDay = null
                    nav.dataChanged()
                }
            }
            Payments(ofInvoice) { undo(it) }

            Text("Parcelas", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            purchases.filter { it.cardId == screen.cardId }.forEach { purchase ->
                purchase.installments.filter { it.invoice == month }.forEach { part ->
                    ItemCard(
                        title = purchase.supplier,
                        subtitle = "Parcela ${part.number} de ${purchase.installments.size} · " +
                            "compra em ${purchase.date.brazilian()}",
                        trailing = Money.format(part.amountCents),
                        onClick = { nav.go(Screen.PurchaseDetail(purchase.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Payments(payments: List<InvoicePayment>, onUndo: (Long) -> Unit) {
    payments.forEach { payment ->
        Text("Pago ${Money.format(payment.amountCents)} em ${payment.paidDate.brazilian()}")
        SecondaryButton("Desfazer pagamento de ${Money.format(payment.amountCents)}") { onUndo(payment.id) }
    }
}
