package com.lucasrech.thebill.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.usecase.InvoiceCalendar
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.AppIconButton
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.MonthSelector
import com.lucasrech.thebill.ui.common.ScreenList
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.invoices.invoiceStatus
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth

private val weekDays = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")

private class CalendarData(val invoices: List<Invoice>, val cards: Map<Long, Card>, val alertDays: Int)

/** Calendário das faturas pelo dia do vencimento, por mês ou por ano. */
@Composable
fun CalendarRoute(screen: Screen.Calendar, app: AppGraph, nav: Navigator) {
    val data = remember(screen, nav.dataVersion) {
        CalendarData(
            Invoices.build(app.purchases.purchases(), app.invoices.payments()),
            app.cards.cards().associateBy { it.id },
            app.settings.settings().alertDays,
        )
    }
    val today = LocalDate.now()
    var view by rememberSaveable { mutableIntStateOf(0) }
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    var selectedDay by rememberSaveable { mutableIntStateOf(0) }
    val month = YearMonth.parse(monthText)
    fun show(other: YearMonth) {
        monthText = other.toString()
        selectedDay = 0
    }

    ScreenList("Calendário") {
        item { ChoiceChips(listOf("Mensal", "Anual"), view) { view = it } }
        if (view == 0) {
            val byDay = InvoiceCalendar.byDay(data.invoices, month)
            val all = byDay.values.flatten()
            val shown = if (selectedDay == 0) all else byDay[month.atDay(selectedDay)].orEmpty()

            item { MonthSelector(month) { show(it) } }
            item {
                MonthGrid(month, byDay, today, selectedDay) { day ->
                    selectedDay = if (selectedDay == day) 0 else day
                }
            }
            item { AmountSummary("Faturas do mês", all.sumOf { it.totalCents }) }
            if (selectedDay != 0) {
                item { SecondaryButton("Mostrar o mês todo") { selectedDay = 0 } }
            }
            if (shown.isEmpty()) {
                item { Text(if (selectedDay == 0) "Nenhuma fatura neste mês." else "Nenhuma fatura neste dia.") }
            }
            shown.forEach { invoice ->
                item(key = "${invoice.cardId}-${invoice.month}") {
                    val card = data.cards[invoice.cardId]
                    val (status, tone) = invoiceStatus(invoice, card, today, data.alertDays)
                    ItemCard(
                        title = card?.nickname.orEmpty(),
                        subtitle = "Vence ${invoice.dueDate.brazilian()}",
                        trailing = Money.format(invoice.totalCents),
                        badge = status,
                        badgeTone = tone,
                        onClick = { nav.go(Screen.InvoiceDetail(invoice.cardId, invoice.month.toString())) },
                    )
                }
            }
        } else {
            item { YearSelector(month.year) { show(month.withYear(it)) } }
            val year = InvoiceCalendar.year(data.invoices, month.year)
            item { AmountSummary("Faturas de ${month.year}", year.sumOf { m -> m.second.sumOf { it.totalCents } }) }
            year.forEach { (other, invoices) ->
                item(key = "year-$other") {
                    val name = other.brazilian().replaceFirstChar { it.uppercase() }
                    SectionCard {
                        Text(name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                        if (invoices.isEmpty()) {
                            Text("Sem faturas.")
                        } else {
                            Text(
                                Money.format(invoices.sumOf { it.totalCents }),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            invoices.forEach {
                                val card = data.cards[it.cardId]
                                val status = invoiceStatus(it, card, today, data.alertDays).first
                                Text(
                                    "Dia ${it.dueDate.dayOfMonth} · ${card?.nickname.orEmpty()} · " +
                                        "${Money.format(it.totalCents)} · $status",
                                )
                            }
                        }
                        SecondaryButton("Abrir $name") {
                            show(other)
                            view = 0
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearSelector(year: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AppIconButton(R.drawable.ic_chevron_left, "Ano anterior", { onChange(year - 1) })
        Text(
            year.toString(),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        AppIconButton(R.drawable.ic_chevron_right, "Próximo ano", { onChange(year + 1) })
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    byDay: Map<LocalDate, List<Invoice>>,
    today: LocalDate,
    selectedDay: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            weekDays.forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        InvoiceCalendar.grid(month).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                week.forEach { date ->
                    if (date == null) {
                        Box(Modifier.weight(1f))
                    } else {
                        Day(
                            date = date,
                            invoices = byDay[date].orEmpty(),
                            isToday = date == today,
                            isSelected = date.dayOfMonth == selectedDay,
                            late = date < today,
                            modifier = Modifier.weight(1f),
                        ) { onSelect(date.dayOfMonth) }
                    }
                }
            }
        }
    }
}

/** Com fatura: fundo colorido e valor. "✓" paga, "!" vencida. */
@Composable
private fun Day(
    date: LocalDate,
    invoices: List<Invoice>,
    isToday: Boolean,
    isSelected: Boolean,
    late: Boolean,
    modifier: Modifier,
    onTap: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val open = invoices.sumOf { it.openCents }
    val overdue = open > 0 && late
    val background = when {
        invoices.isEmpty() -> scheme.surfaceContainerLow
        overdue -> scheme.errorContainer
        open == 0L -> scheme.secondaryContainer
        else -> scheme.primaryContainer
    }
    val content = when {
        invoices.isEmpty() -> scheme.onSurface
        overdue -> scheme.onErrorContainer
        open == 0L -> scheme.onSecondaryContainer
        else -> scheme.onPrimaryContainer
    }
    val mark = when {
        invoices.isEmpty() -> ""
        open == 0L -> "✓ "
        overdue -> "! "
        else -> ""
    }
    val value = invoices.sumOf { it.totalCents }
    val spoken = buildString {
        append("Dia ${date.dayOfMonth}")
        if (isToday) append(", hoje")
        if (invoices.isNotEmpty()) {
            append(", ${invoices.size} fatura(s), ${Money.format(value)}")
            if (open == 0L) append(", paga")
            if (overdue) append(", vencida")
        }
    }
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(background)
            .then(
                if (isSelected || isToday) {
                    Modifier.border(BorderStroke(if (isSelected) 3.dp else 1.dp, scheme.primary), shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onTap)
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                selected = isSelected
                onClick { onTap(); true }
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(date.dayOfMonth.toString(), color = content, style = MaterialTheme.typography.bodyMedium)
        if (invoices.isNotEmpty()) {
            Text(
                mark + InvoiceCalendar.shortValue(value),
                color = content,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}
