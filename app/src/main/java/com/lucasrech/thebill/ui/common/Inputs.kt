package com.lucasrech.thebill.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private const val MILLIS_PER_DAY = 86_400_000L

/** Data escolhida no calendário. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, date: LocalDate, onChange: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val shown = if (date == LocalDate.now()) "Hoje, ${date.brazilian()}" else date.brazilian()
    val spoken = "$label: ${date.format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ptBr))}"

    OutlinedButton(
        onClick = { picking = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { contentDescription = spoken },
    ) {
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text("$label: $shown", textAlign = TextAlign.Center)
    }

    if (picking) {
        // O seletor trabalha em UTC.
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toEpochDay() * MILLIS_PER_DAY)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onChange(LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PER_DAY)))
                    }
                    picking = false
                }) { Text("Escolher") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = state)
        }
    }
}

/** Escolha única entre opções curtas. Use selected = -1 para nenhuma marcada. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoiceChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, option ->
            FilterChip(
                selected = index == selected,
                onClick = { onSelect(index) },
                label = { Text(option) },
                modifier = Modifier.heightIn(min = 48.dp),
                leadingIcon = if (index == selected) {
                    { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp)) }
                } else null,
            )
        }
    }
}

data class ChoiceOption(
    val label: String,
    val support: String = "",
    @DrawableRes val icon: Int? = null,
)

/** Escolha única em botões grandes, um por linha ou em [columns] colunas. */
@Composable
fun ChoiceList(options: List<ChoiceOption>, selected: Int, onSelect: (Int) -> Unit, columns: Int = 1) {
    val perRow = if (isLargeFont()) 1 else columns.coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.withIndex().chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (index, option) ->
                    Choice(option, index == selected, Modifier.weight(1f)) { onSelect(index) }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Choice(option: ChoiceOption, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val content = if (selected) scheme.onSecondaryContainer else scheme.onSurface
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (selected) scheme.secondaryContainer else scheme.surfaceContainerLow)
            .border(
                BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outline),
                shape,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        option.icon?.let { Icon(painterResource(it), contentDescription = null, tint = content) }
        Column(Modifier.weight(1f)) {
            Text(option.label, style = MaterialTheme.typography.titleMedium, color = content)
            if (option.support.isNotEmpty()) {
                Text(option.support, style = MaterialTheme.typography.bodyMedium, color = content)
            }
        }
        if (selected) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = content)
    }
}

/**
 * Menos, campo digitável e mais. O valor é texto: quem chama converte e calcula o passo.
 * [itemName] completa as descrições do TalkBack ("Aumentar quantidade de Arroz").
 */
@Composable
fun QuantityStepper(
    value: String,
    onValueChange: (String) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    itemName: String = "",
    modifier: Modifier = Modifier.fillMaxWidth(),
    label: String = "Quantidade",
    decimal: Boolean = false,
    canDecrease: Boolean = true,
) {
    val of = if (itemName.isBlank()) "" else " de $itemName"
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIconButton(R.drawable.ic_remove, "Diminuir ${label.lowercase(ptBr)}$of", onDecrease, canDecrease)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.weight(1f),
        )
        AppIconButton(R.drawable.ic_add, "Aumentar ${label.lowercase(ptBr)}$of", onIncrease)
    }
}

/** "<  Janeiro de 2027  >" */
@Composable
fun MonthSelector(month: YearMonth, onChange: (YearMonth) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AppIconButton(R.drawable.ic_chevron_left, "Mês anterior", { onChange(month.minusMonths(1)) })
        Text(
            month.brazilian().replaceFirstChar { it.titlecase(ptBr) },
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        AppIconButton(R.drawable.ic_chevron_right, "Próximo mês", { onChange(month.plusMonths(1)) })
    }
}
