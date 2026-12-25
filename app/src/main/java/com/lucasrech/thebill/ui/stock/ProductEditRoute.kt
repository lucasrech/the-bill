package com.lucasrech.thebill.ui.stock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.model.StockLevel
import com.lucasrech.thebill.ui.common.AlertBanner
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.ChoiceList
import com.lucasrech.thebill.ui.common.ChoiceOption
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DangerTextButton
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.MoneyField
import com.lucasrech.thebill.ui.common.QuantityStepper
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate

private val reasons = listOf("Contagem", "Perda", "Outro")

@Composable
fun ProductEditRoute(screen: Screen.ProductEdit, app: AppGraph, nav: Navigator) {
    val levels = remember(nav.dataVersion) { app.stock.levels() }
    val level = levels.firstOrNull { it.product.id == screen.id }
    if (screen.id != 0L && level == null) {
        Column(Modifier.padding(16.dp)) {
            AppTopBar("Produto", onBack = { nav.back() })
            Text("Produto não encontrado.")
        }
        return
    }
    val product = level?.product

    val startName = product?.name.orEmpty()
    val startUnit = (product?.unit ?: ProductUnit.UN).ordinal
    val startCost = product?.costCents?.takeIf { it > 0 }?.let(Money::plain).orEmpty()
    val startPrice = product?.priceCents?.takeIf { it > 0 }?.let(Money::plain).orEmpty()
    val startMin = Quantity.format(product?.minStock ?: Product.DEFAULT_MIN_STOCK)

    var name by rememberSaveable { mutableStateOf(startName) }
    var unitIndex by rememberSaveable { mutableStateOf(startUnit) }
    var cost by rememberSaveable { mutableStateOf(startCost) }
    var price by rememberSaveable { mutableStateOf(startPrice) }
    var minimum by rememberSaveable { mutableStateOf(startMin) }
    var initial by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var discarding by rememberSaveable { mutableStateOf(false) }
    var counting by rememberSaveable { mutableStateOf(false) }
    var merging by rememberSaveable { mutableStateOf(false) }
    var mergeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    val unit = ProductUnit.entries[unitIndex]
    val costCents = if (cost.isBlank()) 0L else Money.parse(cost)
    val priceCents = if (price.isBlank()) 0L else Money.parse(price)
    val minStock = if (minimum.isBlank()) 0L else Quantity.parse(minimum, unit)
    val initialStock = if (initial.isBlank()) 0L else Quantity.parse(initial, unit)

    val dirty = name != startName || unitIndex != startUnit || cost != startCost ||
        price != startPrice || minimum != startMin || initial.isNotBlank()
    BackHandler(enabled = dirty) { discarding = true }

    fun save() {
        error = when {
            name.isBlank() -> "Falta o nome do produto."
            costCents == null || priceCents == null -> "Digite um valor, como 25,90."
            minStock == null || initialStock == null ->
                if (unit.allowsFraction) "Confira a quantidade." else "Em unidades, use número inteiro."
            else -> try {
                val id = app.stock.saveProduct(
                    Product(screen.id, name, costCents, priceCents, minStock, unit),
                )
                if (screen.id == 0L && initialStock > 0) {
                    app.stock.adjust(id, initialStock, LocalDate.now(), reasons[0])
                }
                nav.dataChanged()
                nav.back()
                null
            } catch (e: IllegalArgumentException) {
                e.message ?: "Não foi possível salvar. Tente de novo."
            } catch (e: Exception) {
                "Não foi possível salvar. Tente de novo."
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppTopBar(
                if (product == null) "Novo produto" else "Produto",
                onBack = { if (dirty) discarding = true else nav.back() },
            )
            Field("Nome", name, { name = it })
            SectionTitle("Vendido por")
            ChoiceChips(listOf("Unidade (un)", "Quilo (kg)", "Metro (m)"), unitIndex) { unitIndex = it }

            if (level == null) {
                Field(
                    "Quantidade em estoque (${unit.symbol})", initial, { initial = it },
                    KeyboardType.Decimal,
                )
            } else {
                SectionCard {
                    Text("Em estoque")
                    SectionTitle(Quantity.format(level.quantity, level.product.unit))
                    SecondaryButton("Contar estoque") { counting = true }
                }
            }

            MoneyField("Custo", cost, { cost = it }, help = "A próxima compra atualiza este valor.")
            MoneyField("Preço de venda", price, { price = it })
            if (costCents != null && priceCents != null && priceCents > 0) {
                if (priceCents < costCents) AlertBanner("O preço de venda é menor que o custo.")
                else Text("Lucro por ${unit.symbol}: ${Money.format(priceCents - costCents)}")
            }
            Field(
                "Avisar quando chegar a (${unit.symbol})", minimum, { minimum = it }, KeyboardType.Decimal,
                help = "Use 0 para não avisar.", imeAction = ImeAction.Done,
            )

            if (level != null) {
                SecondaryButton("Juntar produtos repetidos") { merging = true }
                DangerTextButton("Excluir produto") { deleting = true }
            }
        }
        BottomActionBar {
            error?.let { ErrorText(it) }
            BigButton("Salvar produto") { save() }
        }
    }

    if (discarding) {
        DiscardDialog(onDiscard = { discarding = false; nav.back() }, onDismiss = { discarding = false })
    }

    if (counting && level != null) {
        CountDialog(level, onDismiss = { counting = false }) { delta, reason ->
            counting = false
            try {
                if (delta != 0L) {
                    app.stock.adjust(level.product.id, delta, LocalDate.now(), reason)
                    nav.dataChanged()
                }
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Não foi possível salvar. Tente de novo."
            }
        }
    }

    if (merging && level != null) {
        val others = levels.filter { it.product.id != screen.id && it.product.unit == level.product.unit }
        AlertDialog(
            onDismissRequest = { merging = false },
            title = { Text("Qual é o mesmo que ${level.product.name}?") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (others.isEmpty()) Text("Não há outro produto com a mesma unidade.")
                    ChoiceList(
                        others.map {
                            ChoiceOption(it.product.name, Quantity.format(it.quantity, it.product.unit))
                        },
                        selected = -1,
                        onSelect = { mergeId = others[it].product.id; merging = false },
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { merging = false }) { Text("Cancelar") } },
        )
    }

    val other = levels.firstOrNull { it.product.id == mergeId }
    if (other != null && level != null) {
        ConfirmDialog(
            title = "Juntar ${other.product.name} em ${level.product.name}?",
            message = "Compras, vendas e estoque passam para ${level.product.name}. " +
                "${other.product.name} será apagado. Não dá para desfazer.",
            onConfirm = {
                mergeId = null
                try {
                    app.stock.merge(other.product.id, screen.id)
                    // A junção pode mudar o custo; não regravar o valor antigo.
                    app.stock.levels().firstOrNull { it.product.id == screen.id }?.let {
                        cost = it.product.costCents.takeIf { c -> c > 0 }?.let(Money::plain).orEmpty()
                    }
                    error = null
                    nav.dataChanged()
                } catch (e: Exception) {
                    error = e.message ?: "Não foi possível juntar. Tente de novo."
                }
            },
            onDismiss = { mergeId = null },
            confirmLabel = "Juntar",
            destructive = true,
        )
    }

    if (deleting && product != null) {
        ConfirmDialog(
            title = "Excluir ${product.name}?",
            message = "O produto e as contagens de estoque serão apagados.",
            onConfirm = {
                deleting = false
                if (app.stock.deleteProduct(product.id)) {
                    nav.back()
                    nav.dataChanged()
                } else {
                    error = "Este produto tem compras ou vendas e não pode ser excluído."
                }
            },
            onDismiss = { deleting = false },
        )
    }
}

/** Informa quanto há de verdade; a diferença vira um ajuste de estoque. */
@Composable
private fun CountDialog(level: StockLevel, onDismiss: () -> Unit, onConfirm: (Long, String) -> Unit) {
    val unit = level.product.unit
    var text by rememberSaveable { mutableStateOf(Quantity.format(maxOf(level.quantity, 0L))) }
    var reason by rememberSaveable { mutableStateOf(0) }
    val counted = Quantity.parse(text, unit)

    fun step(amount: Long) {
        text = Quantity.format(((counted ?: 0L) + amount).coerceIn(0L, Quantity.MAX))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contar estoque") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quanto há agora de ${level.product.name}?")
                QuantityStepper(
                    value = text,
                    onValueChange = { text = it },
                    onDecrease = { step(-Quantity.SCALE) },
                    onIncrease = { step(Quantity.SCALE) },
                    itemName = level.product.name,
                    label = "Quantidade (${unit.symbol})",
                    decimal = unit.allowsFraction,
                )
                Text("Motivo")
                ChoiceChips(reasons, reason) { reason = it }
                if (counted == null) ErrorText("Confira a quantidade.")
            }
        },
        confirmButton = {
            TextButton(
                onClick = { counted?.let { onConfirm(it - level.quantity, reasons[reason]) } },
                enabled = counted != null,
            ) { Text("Salvar contagem") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
