package com.lucasrech.thebill.ui.purchases

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.usecase.InvoiceCalculator
import com.lucasrech.thebill.domain.usecase.PaymentChange
import com.lucasrech.thebill.domain.usecase.PaymentImpact
import com.lucasrech.thebill.domain.usecase.ProductName
import com.lucasrech.thebill.domain.usecase.PurchaseEdits
import com.lucasrech.thebill.ui.cards.RouteScaffold
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.ChoiceChips
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DateField
import com.lucasrech.thebill.ui.common.EmptyState
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.MoneyField
import com.lucasrech.thebill.ui.common.MonthSelector
import com.lucasrech.thebill.ui.common.QuantityStepper
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun PurchaseEditRoute(screen: Screen.PurchaseEdit, app: AppGraph, nav: Navigator) {
    val cards = remember(screen, nav.dataVersion) { app.cards.cards() }
    val purchases = remember(screen, nav.dataVersion) { app.purchases.purchases() }
    val products = remember(screen, nav.dataVersion) { app.stock.levels().map { it.product } }
    val old = purchases.firstOrNull { it.id == screen.id }
    val title = if (screen.id == 0L) "Nova compra" else "Editar compra"

    when {
        screen.id != 0L && old == null -> RouteScaffold {
            FormColumn(title, onBack = { nav.back() }) { EmptyState("Esta compra não existe mais.") }
        }
        cards.isEmpty() -> RouteScaffold {
            FormColumn(title, onBack = { nav.back() }) {
                EmptyState("Antes da primeira compra, cadastre um cartão.", "Cadastrar cartão") {
                    nav.go(Screen.CardEdit())
                }
            }
        }
        else -> {
            // O cartão da compra registrada por último já vem marcado.
            val lastCard = purchases.maxByOrNull { it.id }?.cardId
            val defaultCard = cards.firstOrNull { it.id == lastCard } ?: cards.first()
            PurchaseForm(title, old, defaultCard, cards, products, app, nav)
        }
    }
}

@Composable
private fun PurchaseForm(
    title: String,
    old: Purchase?,
    defaultCard: Card,
    cards: List<Card>,
    products: List<Product>,
    app: AppGraph,
    nav: Navigator,
) {
    val oldCard = old?.let { purchase -> cards.firstOrNull { it.id == purchase.cardId } }
    val oldShift = if (old != null && oldCard != null) PurchaseEdits.invoiceShift(oldCard, old) else 0
    val oldDifferent = old != null && old.totalCents != old.items.sumOf { it.totalCents }

    var cardId by rememberSaveable { mutableStateOf(old?.cardId ?: defaultCard.id) }
    var epochDay by rememberSaveable { mutableStateOf((old?.date ?: LocalDate.now()).toEpochDay()) }
    var supplier by rememberSaveable { mutableStateOf(old?.supplier.orEmpty()) }
    var drafts by rememberSaveable(stateSaver = ItemDraft.saver) {
        mutableStateOf(
            old?.items?.mapIndexed { index, item -> ItemDraft.of(index, item) } ?: listOf(ItemDraft()),
        )
    }
    var charged by rememberSaveable {
        mutableStateOf(if (old != null && oldDifferent) Money.plain(old.totalCents) else "")
    }
    var showCharged by rememberSaveable { mutableStateOf(oldDifferent) }
    var count by rememberSaveable { mutableStateOf(old?.installments?.size?.toString() ?: "1") }
    var shift by rememberSaveable { mutableStateOf(oldShift) }
    var nextKey by rememberSaveable { mutableStateOf(old?.items?.size ?: 1) }
    // Último produto removido, para "Desfazer".
    var removed by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var removedAt by rememberSaveable { mutableStateOf(0) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var failure by rememberSaveable { mutableStateOf<String?>(null) }
    var discarding by rememberSaveable { mutableStateOf(false) }
    // Compra esperando a decisão sobre o pagamento já marcado.
    var paidPending by remember { mutableStateOf<Pair<Purchase, List<PaymentChange>>?>(null) }
    val payments = remember(nav.dataVersion) { app.invoices.payments() }
    var done by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val signature = listOf(cardId, epochDay, supplier, drafts.map { it.fields() }, charged, count, shift)
        .toString()
    val initialSignature by rememberSaveable { mutableStateOf(signature) }
    val dirty = signature != initialSignature
    fun leave() {
        if (dirty) discarding = true else nav.back()
    }
    BackHandler(enabled = dirty) { discarding = true }

    val card = cards.firstOrNull { it.id == cardId } ?: defaultCard
    val date = LocalDate.ofEpochDay(epochDay)
    val items = drafts.map { it.toItem(products) }
    val itemsTotal = items.filterNotNull().sumOf { it.totalCents }
    val total: Long? = if (charged.isBlank()) itemsTotal else Money.parse(charged)
    val installmentCount = count.toIntOrNull()?.takeIf { it in 1..InvoiceCalculator.MAX_INSTALLMENTS }
    val computed = InvoiceCalculator.firstInvoice(card, date)
    val firstInvoice = computed.plusMonths(shift.toLong())
    val installments =
        if (total != null && installmentCount != null && total >= installmentCount) {
            if (old == null) {
                InvoiceCalculator.installments(card, total, installmentCount, firstInvoice)
            } else {
                PurchaseEdits.installments(old, card, date, total, installmentCount, firstInvoice)
            }
        } else {
            emptyList()
        }

    val supplierError = if (supplier.isBlank()) "De quem você comprou?" else null
    val totalError = when {
        total == null -> "Digite um valor, como 25,90."
        total <= 0 -> "O total precisa ser maior que zero."
        else -> null
    }
    val countError = when {
        installmentCount == null -> "Escolha de 1 a ${InvoiceCalculator.MAX_INSTALLMENTS} parcelas."
        total != null && total > 0 && total < installmentCount -> "Parcelas demais para este total."
        else -> null
    }
    val error = supplierError
        ?: "Falta o nome, a quantidade ou o custo.".takeIf { items.any { it == null } }
        ?: totalError
        ?: countError

    fun update(draft: ItemDraft) {
        drafts = drafts.map { if (it.key == draft.key) draft else it }
    }

    // Trocar cartão ou data refaz o ajuste da fatura; voltar ao original recupera o que estava gravado.
    fun resetShift(newCard: Long, newDay: Long) {
        shift = if (old != null && newCard == old.cardId && newDay == old.date.toEpochDay()) oldShift else 0
    }

    fun store(purchase: Purchase, paymentChanges: List<PaymentChange>) {
        try {
            if (old == null) app.purchases.addPurchase(purchase)
            else app.purchases.updatePurchase(purchase, paymentChanges)
            done = true
            Toast.makeText(context, "Compra salva. Estoque atualizado.", Toast.LENGTH_LONG).show()
            nav.dataChanged()
            nav.back()
        } catch (e: IllegalArgumentException) {
            failure = e.message ?: "Não foi possível salvar. Tente de novo."
        } catch (e: Exception) {
            failure = "Não foi possível salvar. Tente de novo."
        }
    }

    fun save() {
        tried = true
        failure = null
        if (done || error != null || total == null) return
        val purchase = Purchase(
            id = old?.id ?: 0,
            cardId = card.id,
            date = date,
            supplier = supplier.trim(),
            totalCents = total,
            items = items.filterNotNull(),
            installments = installments,
        )
        val changes = if (old == null) emptyList() else
            run {
            val all = app.purchases.purchases()
            PaymentImpact.changes(all, all.map { if (it.id == old.id) purchase else it }, payments)
        }
        if (changes.isEmpty()) store(purchase, emptyList()) else paidPending = purchase to changes
    }

    RouteScaffold(
        bottomBar = {
            BottomActionBar {
                (failure ?: error?.takeIf { tried })?.let { ErrorText(it) }
                val amount = total?.takeIf { it > 0 }?.let { " · ${Money.format(it)}" }.orEmpty()
                BigButton("Salvar compra$amount") { save() }
            }
        },
    ) {
        FormColumn(title, onBack = { leave() }) {
            BlockTitle("1. Onde e quando")
            CardPicker(cards, card.id) {
                cardId = it
                resetShift(it, epochDay)
            }
            DateField("Data", date) {
                epochDay = it.toEpochDay()
                resetShift(cardId, it.toEpochDay())
            }
            Field("Fornecedor", supplier, { supplier = it }, errorText = supplierError.takeIf { tried })

            HorizontalDivider()
            BlockTitle("2. Produtos")
            drafts.forEachIndexed { index, draft ->
                key(draft.key) {
                    ItemEditor(
                        number = index + 1,
                        draft = draft,
                        products = products,
                        tried = tried,
                        onChange = { update(it) },
                        onRemove = if (drafts.size == 1) null else {
                            {
                                removed = draft.fields()
                                removedAt = index
                                drafts = drafts.filter { it.key != draft.key }
                            }
                        },
                    )
                }
            }
            if (removed.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Produto removido.", Modifier.weight(1f))
                    TextButton(onClick = {
                        drafts = drafts.toMutableList().apply {
                            add(removedAt.coerceIn(0, size), ItemDraft.fromFields(removed))
                        }
                        removed = emptyList()
                    }) { Text("Desfazer") }
                }
            }
            SecondaryButton("Adicionar produto") {
                drafts = drafts + ItemDraft(key = nextKey)
                nextKey++
            }

            BlockTitle("3. Pagamento")
            Text("Soma dos produtos: ${Money.format(itemsTotal)}", style = MaterialTheme.typography.titleMedium)
            if (showCharged) {
                MoneyField(
                    "Valor no cartão", charged, { charged = it },
                    errorText = totalError.takeIf { tried && charged.isNotBlank() },
                    help = "Com juros ou desconto. Vazio usa a soma dos produtos.",
                )
            } else {
                TextButton(onClick = { showCharged = true }) { Text("O valor no cartão foi diferente?") }
            }
            QuantityStepper(
                value = count,
                onValueChange = { count = it },
                onDecrease = {
                    count = ((count.toIntOrNull() ?: 1) - 1).coerceIn(1, InvoiceCalculator.MAX_INSTALLMENTS)
                        .toString()
                },
                onIncrease = {
                    count = ((count.toIntOrNull() ?: 0) + 1).coerceIn(1, InvoiceCalculator.MAX_INSTALLMENTS)
                        .toString()
                },
                label = "Parcelas",
                canDecrease = (count.toIntOrNull() ?: 1) > 1,
            )
            if (tried) countError?.let { ErrorText(it) }

            Text("Fatura da 1ª parcela", style = MaterialTheme.typography.bodyLarge)
            MonthSelector(firstInvoice) { month: YearMonth ->
                shift = ChronoUnit.MONTHS.between(computed, month).toInt().coerceIn(-12, 12)
            }
            installments.firstOrNull()?.let { first ->
                val equal = installments.all { it.amountCents == first.amountCents }
                val amounts = if (equal) {
                    "${installments.size}x de ${Money.format(first.amountCents)}"
                } else {
                    "${installments.size}x, a 1ª de ${Money.format(first.amountCents)}"
                }
                Text(
                    "$amounts · 1ª vence ${first.dueDate.brazilian()}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }

    paidPending?.let { (purchase, changes) ->
        PaidPurchaseDialog(
            cents = PaymentImpact.removedCents(changes, payments),
            onKeep = { paidPending = null; store(purchase, emptyList()) },
            onUndo = { paidPending = null; store(purchase, changes) },
            onDismiss = { paidPending = null },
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

@Composable
private fun BlockTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun ItemEditor(
    number: Int,
    draft: ItemDraft,
    products: List<Product>,
    tried: Boolean,
    onChange: (ItemDraft) -> Unit,
    onRemove: (() -> Unit)?,
) {
    val existing = draft.existing(products)
    val unit = existing?.unit ?: draft.unit
    val millis = draft.millis(unit)
    val cents = Money.parse(draft.cost)

    Field(
        "Produto $number", draft.name, { onChange(draft.copy(name = it)) },
        errorText = "Falta o nome.".takeIf { tried && draft.name.isBlank() },
    )

    // Sugestões de produtos cadastrados enquanto o nome não bate com nenhum.
    val typed = ProductName.key(draft.name)
    if (existing == null && typed.isNotEmpty()) {
        products.filter { typed in ProductName.key(it.name) }.take(4).forEach { product ->
            SecondaryButton("Usar ${product.name}") {
                onChange(
                    draft.copy(
                        name = product.name,
                        linkedName = product.name,
                        productId = product.id,
                        unit = product.unit,
                        cost = draft.cost.ifBlank { Money.plain(product.costCents) },
                    ),
                )
            }
        }
    }

    if (existing == null) {
        val units = ProductUnit.entries
        Text("Unidade", style = MaterialTheme.typography.bodyLarge)
        ChoiceChips(units.map { it.symbol }, units.indexOf(draft.unit)) { onChange(draft.copy(unit = units[it])) }
    }

    val step = Quantity.SCALE
    QuantityStepper(
        value = draft.quantity,
        onValueChange = { onChange(draft.copy(quantity = it)) },
        onDecrease = {
            val current = millis ?: step
            if (current > step) onChange(draft.copy(quantity = Quantity.format(current - step)))
        },
        onIncrease = {
            val next = ((millis ?: 0L) + step).coerceAtMost(Quantity.MAX)
            onChange(draft.copy(quantity = Quantity.format(next)))
        },
        itemName = draft.name,
        label = "Quantidade (${unit.symbol})",
        decimal = unit.allowsFraction,
        canDecrease = millis != null && millis > step,
    )
    if (millis == null && (tried || draft.quantity.isNotBlank())) {
        ErrorText(
            if (unit.allowsFraction) "Digite uma quantidade, como 1,5."
            else "Digite uma quantidade inteira, como 2.",
        )
    }

    MoneyField(
        "Custo por ${unit.symbol}", draft.cost, { onChange(draft.copy(cost = it)) },
        errorText = "Digite um valor, como 25,90.".takeIf {
            cents == null && (tried || draft.cost.isNotBlank())
        },
    )
    if (millis != null && cents != null) {
        Text("Subtotal: ${Money.format(Quantity.total(millis, cents))}")
    }
    if (onRemove != null) TextButton(onClick = onRemove) { Text("Remover produto $number") }
    HorizontalDivider()
}
