package com.lucasrech.thebill.ui.purchases

import androidx.compose.runtime.Composable
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.ui.common.ChoiceList
import com.lucasrech.thebill.ui.common.ChoiceOption

/** Um cartão por linha e, por último, "Outros"; o marcado tem visto e borda. */
@Composable
internal fun CardPicker(cards: List<Card>, selected: Long, onSelect: (Long) -> Unit) {
    ChoiceList(
        options = cards.map { ChoiceOption(it.nickname, "fecha dia ${it.closingDay} · vence dia ${it.dueDay}") } +
            ChoiceOption("Outros", "dinheiro, Pix, boleto... sai do saldo na data"),
        selected = if (selected == OTHER_PAYMENT_ID) cards.size else cards.indexOfFirst { it.id == selected },
        onSelect = { onSelect(cards.getOrNull(it)?.id ?: OTHER_PAYMENT_ID) },
    )
}
