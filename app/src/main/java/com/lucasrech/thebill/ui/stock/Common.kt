package com.lucasrech.thebill.ui.stock

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.ScreenList
import com.lucasrech.thebill.ui.common.isLargeFont

/** Lista com a ação principal: botão flutuante ou, com fonte grande, botão fixo embaixo. */
@Composable
internal fun ListWithAction(
    title: String,
    action: String,
    onAction: () -> Unit,
    onBack: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    if (isLargeFont()) {
        Column(Modifier.fillMaxSize()) {
            ScreenList(title, Modifier.weight(1f), onBack, content)
            Box(Modifier.padding(16.dp)) { BigButton(action, onAction) }
        }
    } else {
        Box(Modifier.fillMaxSize()) {
            ScreenList(title, onBack = onBack, content = content)
            // Texto como conteúdo: a variante com `text =` não o expõe para o leitor de tela.
            ExtendedFloatingActionButton(
                onClick = onAction,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(action)
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun DiscardDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        message = "Descartar o que foi digitado?",
        onConfirm = onDiscard,
        onDismiss = onDismiss,
        confirmLabel = "Descartar",
        destructive = true,
    )
}
