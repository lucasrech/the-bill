package com.lucasrech.thebill.domain.repository

import com.lucasrech.thebill.domain.usecase.PaymentChange
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Expense
import com.lucasrech.thebill.domain.model.ExpensePayment
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.Product
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.model.Settings
import com.lucasrech.thebill.domain.model.StockLevel
import java.time.LocalDate
import java.time.YearMonth

interface CardRepository {
    fun cards(): List<Card>
    fun saveCard(card: Card)

    /** Apaga o cartão junto com as compras, parcelas e pagamentos dele. */
    fun deleteCard(id: Long)
}

interface PurchaseRepository {
    fun purchases(): List<Purchase>

    /**
     * Item sem productId: acha o produto pelo nome ou cria.
     * IllegalArgumentException se houver quantidade fracionada em produto "un".
     */
    fun addPurchase(purchase: Purchase)

    /**
     * Substitui itens e parcelas pelos recebidos (ver PurchaseEdits.installments).
     * Se o nome de um item mudou na tela, envie productId = null.
     */
    fun updatePurchase(purchase: Purchase, paymentChanges: List<PaymentChange> = emptyList())
    fun deletePurchase(id: Long, paymentChanges: List<PaymentChange> = emptyList())
}

interface InvoiceRepository {
    fun payments(): List<InvoicePayment>

    /** Acrescenta um pagamento; amountCents é só o que foi pago desta vez. */
    fun pay(payment: InvoicePayment)
    fun unpay(paymentId: Long)
}

interface StockRepository {
    fun levels(): List<StockLevel>

    /**
     * Cria (id 0) ou atualiza e retorna o id. IllegalArgumentException se o nome for vazio ou duplicado,
     * ou se a unidade "un" não comportar quantidades fracionadas já registradas.
     */
    fun saveProduct(product: Product): Long

    /** [delta] em milésimos, positivo ou negativo. */
    fun adjust(productId: Long, delta: Long, date: LocalDate, reason: String)

    /** Move compras, vendas e ajustes e apaga [fromId]. IllegalArgumentException se as unidades diferirem. */
    fun merge(fromId: Long, intoId: Long)

    /** false se há compras ou vendas. */
    fun deleteProduct(id: Long): Boolean
}

interface SaleRepository {
    fun sales(): List<Sale>
    fun addSale(sale: Sale)
    fun deleteSale(id: Long)
    fun setReceived(saleId: Long, number: Int, date: LocalDate?)
}

interface ExpenseRepository {
    fun expenses(): List<Expense>
    fun payments(): List<ExpensePayment>
    fun save(expense: Expense)

    /** Apaga também os pagamentos. Para só encerrar uma despesa mensal, salve com endMonth. */
    fun delete(id: Long)
    fun pay(payment: ExpensePayment)
    fun unpay(expenseId: Long, month: YearMonth)
}

interface SettingsRepository {
    fun settings(): Settings
    fun save(settings: Settings)
}
