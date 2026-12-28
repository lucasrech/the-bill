package com.lucasrech.thebill.ui.purchases

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lucasrech.thebill.domain.model.Money

/** A mudança mexe em fatura já paga: o usuário decide o destino do pagamento. */
@Composable
fun PaidPurchaseDialog(cents: Long, onKeep: () -> Unit, onUndo: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Essa compra já foi paga") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "${Money.format(cents)} marcados como pagos ficam sem compra.\n\n" +
                        "Se você pagou mesmo ao banco, mantenha o pagamento. " +
                        "Se marcou por engano, desfaça: o valor deixa de sair do saldo.",
                )
                TextButton(onClick = onKeep, modifier = Modifier.fillMaxWidth()) { Text("Manter o pagamento") }
                TextButton(onClick = onUndo, modifier = Modifier.fillMaxWidth()) { Text("Desfazer o pagamento") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
