package com.lucasrech.thebill.ui.purchases

import androidx.compose.runtime.Composable
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.ui.common.ChoiceList
import com.lucasrech.thebill.ui.common.ChoiceOption

/** Um cartão por linha; o marcado tem visto e borda. */
@Composable
internal fun CardPicker(cards: List<Card>, selected: Long, onSelect: (Long) -> Unit) {
    ChoiceList(
        options = cards.map { ChoiceOption(it.nickname, "fecha dia ${it.closingDay} · vence dia ${it.dueDay}") },
        selected = cards.indexOfFirst { it.id == selected },
        onSelect = { onSelect(cards[it].id) },
    )
}
