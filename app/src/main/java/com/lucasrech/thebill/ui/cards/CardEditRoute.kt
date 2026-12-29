package com.lucasrech.thebill.ui.cards

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DangerTextButton
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.MoneyField
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen

@Composable
fun CardEditRoute(screen: Screen.CardEdit, app: AppGraph, nav: Navigator) {
    val card = remember(screen, nav.dataVersion) { app.cards.cards().firstOrNull { it.id == screen.id } }
    if (screen.id != 0L && card == null) {
        RouteScaffold {
            FormColumn("Cartão", onBack = { nav.back() }) { EmptyState("Este cartão não existe mais.") }
        }
    } else {
        CardForm(card, app, nav)
    }
}

@Composable
private fun CardForm(card: Card?, app: AppGraph, nav: Navigator) {
    val initialNickname = card?.nickname.orEmpty()
    val initialClosing = card?.closingDay?.toString().orEmpty()
    val initialDue = card?.dueDay?.toString().orEmpty()
    val initialLimit = card?.let { Money.plain(it.limitCents) }.orEmpty()

    var nickname by rememberSaveable { mutableStateOf(initialNickname) }
    var closing by rememberSaveable { mutableStateOf(initialClosing) }
    var due by rememberSaveable { mutableStateOf(initialDue) }
    var limit by rememberSaveable { mutableStateOf(initialLimit) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var failure by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var discarding by rememberSaveable { mutableStateOf(false) }
    // Evita gravar duas vezes com um toque duplo.
    var done by remember { mutableStateOf(false) }

    val closingDay = closing.toIntOrNull()?.takeIf { it in 1..31 }
    val dueDay = due.toIntOrNull()?.takeIf { it in 1..31 }
    val limitCents = Money.parse(limit)
    val nicknameError = if (nickname.isBlank()) "Dê um apelido ao cartão." else null
    val closingError = if (closingDay == null) "Use um dia de 1 a 31." else null
    val dueError = when {
        dueDay == null -> "Use um dia de 1 a 31."
        dueDay == closingDay -> "Fechamento e vencimento precisam ser em dias diferentes."
        else -> null
    }
    val limitError = if (limitCents == null) "Digite um valor, como 25,90." else null

    val dirty = nickname != initialNickname || closing != initialClosing ||
        due != initialDue || limit != initialLimit
    fun leave() {
        if (dirty) discarding = true else nav.back()
    }
    BackHandler(enabled = dirty) { discarding = true }

    fun save() {
        tried = true
        failure = null
        if (done || nicknameError != null || closingError != null || dueError != null || limitError != null) return
        if (closingDay == null || dueDay == null || limitCents == null) return
        try {
            app.cards.saveCard(Card(card?.id ?: 0, nickname.trim(), closingDay, dueDay, limitCents))
            done = true
            nav.dataChanged()
            nav.back()
        } catch (e: Exception) {
            failure = "Não foi possível salvar. Tente de novo."
        }
    }

    val invalid = listOfNotNull(nicknameError, closingError, dueError, limitError).firstOrNull()

    RouteScaffold(
        bottomBar = {
            BottomActionBar {
                (failure ?: invalid?.takeIf { tried })?.let { ErrorText(it) }
                BigButton("Salvar cartão") { save() }
            }
        },
    ) {
        FormColumn(if (card == null) "Novo cartão" else "Editar cartão", onBack = { leave() }) {
            Field(
                "Apelido", nickname, { nickname = it },
                errorText = nicknameError.takeIf { tried },
                help = "Ex.: Nubank da loja. Nunca digite o número do cartão.",
            )
            Field(
                "Dia do fechamento", closing, { closing = it }, KeyboardType.Number,
                errorText = closingError.takeIf { tried }, help = "Está na sua fatura.",
            )
            Field(
                "Dia do vencimento", due, { due = it }, KeyboardType.Number,
                errorText = dueError.takeIf { tried }, help = "Está na sua fatura.",
            )
            MoneyField(
                "Limite", limit, { limit = it },
                errorText = limitError.takeIf { tried }, imeAction = ImeAction.Done,
            )
            if (card != null) {
                Text("Mudar os dias vale só para compras novas.")
                DangerTextButton("Excluir cartão") { deleting = true }
            }
        }
    }

    if (deleting && card != null) {
        val purchaseCount = remember { app.purchases.purchases().count { it.cardId == card.id } }
        ConfirmDialog(
            title = "Excluir o cartão ${card.nickname}?",
            message = deleteWarning(purchaseCount),
            onConfirm = {
                deleting = false
                try {
                    app.cards.deleteCard(card.id)
                    done = true
                    nav.dataChanged()
                    nav.back()
                } catch (e: Exception) {
                    failure = "Não foi possível excluir. Tente de novo."
                }
            },
            onDismiss = { deleting = false },
        )
    }
    if (discarding) {
        ConfirmDialog(
            message = "Descartar o que foi digitado?",
            confirmLabel = "Descartar",
            destructive = true,
            onConfirm = { discarding = false; nav.back() },
            onDismiss = { discarding = false },
        )
    }
}

private fun deleteWarning(purchases: Int): String {
    if (purchases == 0) return "Este cartão não tem compras."
    val what = if (purchases == 1) "1 compra deste cartão" else "$purchases compras deste cartão"
    return "Também serão apagados: $what, as parcelas e os pagamentos das faturas. " +
        "Os produtos dessas compras saem do estoque. Não dá para desfazer."
}
