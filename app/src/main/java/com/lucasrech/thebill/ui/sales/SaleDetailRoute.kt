package com.lucasrech.thebill.ui.sales

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DangerTextButton
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.common.StatusLabel
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import com.lucasrech.thebill.ui.stock.SectionTitle
import java.time.LocalDate

@Composable
fun SaleDetailRoute(screen: Screen.SaleDetail, app: AppGraph, nav: Navigator) {
    val sale = remember(nav.dataVersion) { app.sales.sales().firstOrNull { it.id == screen.id } }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppTopBar("Venda", onBack = { nav.back() })
        if (sale == null) {
            Text("Venda não encontrada.")
            return@Column
        }

        AmountSummary("Total", sale.totalCents)
        Text("${sale.date.brazilian()} · ${sale.method.label}")
        if (sale.customer.isNotBlank()) Text("Cliente: ${sale.customer}")

        SectionTitle("Produtos")
        sale.items.forEach {
            SectionCard {
                Text(it.name)
                Text(
                    "${Quantity.format(it.quantity, it.unit)} × ${Money.format(it.unitPriceCents)} = " +
                        Money.format(it.totalCents),
                )
            }
        }

        SectionTitle("Recebimento")
        sale.receivables.forEach { part ->
            val received = part.receivedDate
            SectionCard {
                Text("${part.number}ª de ${sale.receivables.size} · ${Money.format(part.amountCents)}")
                when {
                    sale.method != PaymentMethod.STORE_CREDIT -> {
                        val date = received ?: part.dueDate
                        Text((if (date > today) "Entra em " else "Entrou em ") + date.brazilian())
                    }
                    received != null -> {
                        StatusLabel("Recebido em ${received.brazilian()}", Tone.OK)
                        SecondaryButton("Desfazer recebimento") {
                            app.sales.setReceived(sale.id, part.number, null)
                            nav.dataChanged()
                        }
                    }
                    else -> {
                        if (part.dueDate < today) {
                            StatusLabel("Vencido desde ${part.dueDate.brazilian()}", Tone.DANGER)
                        } else {
                            Text("Vence ${part.dueDate.brazilian()}")
                        }
                        SecondaryButton("Marcar como recebido hoje") {
                            app.sales.setReceived(sale.id, part.number, today)
                            nav.dataChanged()
                        }
                    }
                }
            }
        }

        DangerTextButton("Excluir venda") { deleting = true }
    }

    if (deleting && sale != null) {
        ConfirmDialog(
            title = "Excluir a venda de ${Money.format(sale.totalCents)}?",
            message = "Os produtos voltam ao estoque e os recebimentos desta venda são apagados.",
            onConfirm = {
                deleting = false
                app.sales.deleteSale(sale.id)
                nav.back()
                nav.dataChanged()
            },
            onDismiss = { deleting = false },
        )
    }
}
