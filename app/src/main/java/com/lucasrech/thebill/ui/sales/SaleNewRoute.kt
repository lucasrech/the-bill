package com.lucasrech.thebill.ui.sales

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.model.SaleItem
import com.lucasrech.thebill.domain.model.StockLevel
import com.lucasrech.thebill.domain.usecase.InvoiceCalculator
import com.lucasrech.thebill.domain.usecase.ProductName
import com.lucasrech.thebill.domain.usecase.SaleSchedule
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.ChoiceList
import com.lucasrech.thebill.ui.common.ChoiceOption
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DateField
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.MoneyField
import com.lucasrech.thebill.ui.common.QuantityStepper
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import com.lucasrech.thebill.ui.stock.DiscardDialog
import com.lucasrech.thebill.ui.stock.SectionTitle
import java.time.LocalDate

private const val SHORT_LIST = 6
private const val MAX_CREDIT = 12

/** Texto digitado por produto. Vira uma String só: um valor salvo nunca pode ser nulo. */
private val textsSaver = Saver<Map<Long, String>, String>(
    save = { map -> map.entries.joinToString("\n") { "${it.key}\t${it.value}" } },
    restore = { saved ->
        saved.split("\n").filter { it.isNotEmpty() }.associate {
            it.substringBefore("\t").toLong() to it.substringAfter("\t")
        }
    },
)

@Composable
fun SaleNewRoute(screen: Screen.SaleNew, app: AppGraph, nav: Navigator) {
    val levels = remember(nav.dataVersion) { app.stock.levels() }
    val past = remember(nav.dataVersion) { app.sales.sales() }
    // Mais vendidos primeiro.
    val ordered = remember(levels, past) {
        val times = past.flatMap { it.items }.groupingBy { it.productId }.eachCount()
        levels.sortedByDescending { times[it.product.id] ?: 0 }
    }

    var quantities by rememberSaveable(stateSaver = textsSaver) { mutableStateOf(emptyMap<Long, String>()) }
    var prices by rememberSaveable(stateSaver = textsSaver) { mutableStateOf(emptyMap<Long, String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var methodIndex by rememberSaveable { mutableStateOf(-1) }
    var received by rememberSaveable { mutableStateOf("") }
    var customer by rememberSaveable { mutableStateOf("") }
    var inParts by rememberSaveable { mutableStateOf(false) }
    var count by rememberSaveable { mutableStateOf("1") }
    var epochDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var firstDueDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var warning by rememberSaveable { mutableStateOf<String?>(null) }
    var discarding by rememberSaveable { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    val date = LocalDate.ofEpochDay(epochDay)
    val firstDue = firstDueDay?.let(LocalDate::ofEpochDay) ?: date.plusMonths(1)
    val method = PaymentMethod.entries.getOrNull(methodIndex)
    val cart = ordered.filter { it.product.id in quantities }

    fun quantityOf(product: Product): Long? =
        Quantity.parse(quantities[product.id].orEmpty(), product.unit)?.takeIf { it > 0 }

    fun priceOf(product: Product): Long? =
        if (product.priceCents > 0) product.priceCents
        else Money.parse(prices[product.id].orEmpty())?.takeIf { it > 0 }

    val total = cart.sumOf { Quantity.total(quantityOf(it.product) ?: 0L, priceOf(it.product) ?: 0L) }
    val parts = when (method) {
        PaymentMethod.CREDIT -> count.toIntOrNull()?.takeIf { it in 1..MAX_CREDIT }
        PaymentMethod.STORE_CREDIT ->
            if (inParts) count.toIntOrNull()?.takeIf { it in 1..InvoiceCalculator.MAX_INSTALLMENTS } else 1
        else -> 1
    }

    fun step(product: Product, amount: Long) {
        val next = (Quantity.parse(quantities[product.id].orEmpty(), product.unit) ?: 0L) + amount
        quantities = if (next <= 0) quantities - product.id
        else quantities + (product.id to Quantity.format(minOf(next, Quantity.MAX)))
        error = null
    }

    fun save() {
        val chosen = method ?: return
        val number = parts ?: return
        if (saved) return
        try {
            val items = cart.map {
                val product = it.product
                SaleItem(
                    productId = product.id,
                    name = product.name,
                    quantity = requireNotNull(quantityOf(product)),
                    unitPriceCents = requireNotNull(priceOf(product)),
                    unitCostCents = product.costCents,
                    unit = product.unit,
                )
            }
            val value = items.sumOf { it.totalCents }
            val name = if (chosen == PaymentMethod.STORE_CREDIT) customer.trim() else ""
            app.sales.addSale(
                Sale(
                    date = date,
                    method = chosen,
                    customer = name,
                    totalCents = value,
                    items = items,
                    receivables = SaleSchedule.receivables(chosen, date, value, number, firstDue),
                ),
            )
            saved = true
        } catch (e: Exception) {
            error = "Não foi possível salvar. Tente de novo."
            return
        }
        // O preço digitado fica no produto; se falhar, a venda já está salva.
        cart.filter { it.product.priceCents == 0L }.forEach {
            runCatching {
                app.stock.saveProduct(it.product.copy(priceCents = requireNotNull(priceOf(it.product))))
            }
        }
        JustSold.id = app.sales.sales().maxOfOrNull { it.id }
        nav.dataChanged()
        nav.back()
    }

    fun conclude() {
        error = when {
            cart.isEmpty() -> "Adicione um produto."
            cart.any { quantityOf(it.product) == null } -> "Confira as quantidades."
            cart.any { priceOf(it.product) == null } -> "Digite o preço de venda, como 25,90."
            method == null -> "Escolha como foi o pagamento."
            method == PaymentMethod.STORE_CREDIT && customer.isBlank() -> "Quem vai pagar? Digite o nome."
            parts == null -> "Escolha de 1 a " +
                "${if (method == PaymentMethod.CREDIT) MAX_CREDIT else InvoiceCalculator.MAX_INSTALLMENTS} parcelas."
            total < parts -> "Confira o total da venda."
            else -> null
        }
        if (error != null) return
        val short = cart.filter { (quantityOf(it.product) ?: 0L) > it.quantity }
        if (short.isEmpty()) {
            save()
        } else {
            warning = short.joinToString("\n") {
                "${it.product.name}: só há ${Quantity.format(it.quantity, it.product.unit)} em estoque."
            } + "\nVender mesmo assim?"
        }
    }

    val dirty = quantities.isNotEmpty() || customer.isNotBlank()
    BackHandler(enabled = dirty) { discarding = true }

    val key = ProductName.key(query)
    val shown = when {
        key.isNotEmpty() -> ordered.filter { ProductName.key(it.product.name).contains(key) }
        showAll -> ordered
        else -> ordered.filterIndexed { index, level -> index < SHORT_LIST || level.product.id in quantities }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { AppTopBar("Nova venda", onBack = { if (dirty) discarding = true else nav.back() }) }
            if (levels.isEmpty()) {
                item {
                    EmptyState("Nenhum produto. Cadastre um para vender.", "Novo produto") {
                        nav.go(Screen.ProductEdit())
                    }
                }
            } else {
                item { Field("Buscar produto", query, { query = it }) }
                if (shown.isEmpty()) {
                    item { EmptyState("Nada encontrado para “$query”.", "Limpar busca") { query = "" } }
                    item { SecondaryButton("Novo produto") { nav.go(Screen.ProductEdit()) } }
                }
                items(shown, key = { it.product.id }) { level ->
                    val product = level.product
                    if (product.id in quantities) {
                        CartLine(
                            level = level,
                            quantity = quantities[product.id].orEmpty(),
                            onQuantity = { quantities = quantities + (product.id to it) },
                            onStep = { step(product, it) },
                            price = prices[product.id].orEmpty(),
                            onPrice = { prices = prices + (product.id to it) },
                            subtotal = Quantity.total(quantityOf(product) ?: 0L, priceOf(product) ?: 0L),
                        )
                    } else {
                        val stock = "${Quantity.format(level.quantity, product.unit)} em estoque"
                        val value = if (product.priceCents > 0) Money.format(product.priceCents) else "Sem preço"
                        ItemCard(
                            title = product.name,
                            subtitle = "Toque para adicionar · $stock",
                            trailing = value,
                            spoken = "Adicionar ${product.name}, $value, $stock",
                            onClick = { step(product, Quantity.SCALE) },
                        )
                    }
                }
                if (key.isEmpty() && !showAll && shown.size < ordered.size) {
                    item { SecondaryButton("Mostrar todos os produtos") { showAll = true } }
                }

                item { SectionTitle("Como pagou?") }
                item {
                    ChoiceList(
                        PaymentMethod.entries.map { ChoiceOption(it.label, icon = it.icon) },
                        selected = methodIndex,
                        onSelect = { methodIndex = it; count = "1"; error = null },
                        columns = 2,
                    )
                }
                if (method == PaymentMethod.CASH) {
                    item {
                        MoneyField("Valor recebido (opcional)", received, { received = it })
                    }
                    val paid = Money.parse(received)
                    if (paid != null) {
                        item {
                            SectionTitle(
                                if (paid >= total) "Troco: ${Money.format(paid - total)}"
                                else "Faltam ${Money.format(total - paid)}",
                            )
                        }
                    }
                }
                if (method == PaymentMethod.STORE_CREDIT) {
                    item { Field("Nome do cliente", customer, { customer = it }) }
                    val names = past.map { it.customer }.filter { it.isNotBlank() }
                        .distinctBy(ProductName::key)
                        .filter { ProductName.key(it).contains(ProductName.key(customer)) && it != customer }
                        .take(4)
                    if (names.isNotEmpty()) {
                        item { ChoiceChips(names, -1) { customer = names[it] } }
                    }
                    item {
                        ChoiceChips(listOf("À vista", "Parcelado"), if (inParts) 1 else 0) {
                            inParts = it == 1
                            count = if (inParts) "2" else "1"
                        }
                    }
                }
                if (method == PaymentMethod.CREDIT || (method == PaymentMethod.STORE_CREDIT && inParts)) {
                    item {
                        val current = count.toIntOrNull() ?: 1
                        val max =
                            if (method == PaymentMethod.CREDIT) MAX_CREDIT else InvoiceCalculator.MAX_INSTALLMENTS
                        QuantityStepper(
                            value = count,
                            onValueChange = { count = it },
                            onDecrease = { count = (current - 1).coerceIn(1, max).toString() },
                            onIncrease = { count = (current + 1).coerceIn(1, max).toString() },
                            label = "Parcelas",
                            canDecrease = current > 1,
                        )
                    }
                }
                if (method == PaymentMethod.STORE_CREDIT) {
                    item {
                        DateField(if (inParts) "1º vencimento" else "Vencimento", firstDue) {
                            firstDueDay = it.toEpochDay()
                        }
                    }
                }
                if (parts != null && parts > 1 && total >= parts) {
                    item { Text("${parts}x, a primeira de ${Money.format(InvoiceCalculator.split(total, parts).first())}") }
                }
                item { DateField("Data da venda", date) { epochDay = it.toEpochDay() } }
            }
        }
        if (levels.isNotEmpty()) {
            BottomActionBar {
                error?.let { ErrorText(it) }
                BigButton("Concluir venda · ${Money.format(total)}") { conclude() }
            }
        }
    }

    warning?.let { message ->
        ConfirmDialog(
            title = "Estoque insuficiente",
            message = message,
            onConfirm = { warning = null; save() },
            onDismiss = { warning = null },
            confirmLabel = "Vender",
        )
    }
    if (discarding) {
        DiscardDialog(onDiscard = { discarding = false; nav.back() }, onDismiss = { discarding = false })
    }
}

@Composable
private fun CartLine(
    level: StockLevel,
    quantity: String,
    onQuantity: (String) -> Unit,
    onStep: (Long) -> Unit,
    price: String,
    onPrice: (String) -> Unit,
    subtotal: Long,
) {
    val product = level.product
    SectionCard {
        SectionTitle(product.name)
        if (product.priceCents > 0) {
            Text("${Money.format(product.priceCents)} por ${product.unit.symbol}")
        } else {
            Field(
                "Preço por ${product.unit.symbol}", price, onPrice, KeyboardType.Decimal,
                help = "Fica salvo no produto.", prefix = "R$ ",
            )
        }
        QuantityStepper(
            value = quantity,
            onValueChange = onQuantity,
            onDecrease = { onStep(-Quantity.SCALE) },
            onIncrease = { onStep(Quantity.SCALE) },
            itemName = product.name,
            label = "Quantidade",
            decimal = product.unit.allowsFraction,
        )
        Text("Subtotal: ${Money.format(subtotal)}")
    }
}
