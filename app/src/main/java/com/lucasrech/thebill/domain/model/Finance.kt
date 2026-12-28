package com.lucasrech.thebill.domain.model

import java.time.LocalDate
import java.time.YearMonth

/** Identificador da compra paga fora do cartão (dinheiro, Pix, boleto...): sai do saldo na data. */
const val OTHER_PAYMENT_ID = -1L

/** Um pagamento de fatura. Uma fatura pode ter vários (ex.: compra lançada depois de paga). */
data class InvoicePayment(
    val cardId: Long,
    val invoice: YearMonth,
    val paidDate: LocalDate,
    val amountCents: Long,
    val id: Long = 0,
)

data class Invoice(
    val cardId: Long,
    val month: YearMonth,
    val dueDate: LocalDate,
    val totalCents: Long,
    val paidCents: Long,
) {
    val openCents: Long get() = maxOf(totalCents - paidCents, 0)
}

data class Expense(
    val id: Long = 0,
    val description: String,
    val amountCents: Long,
    val firstDate: LocalDate,
    val monthly: Boolean,
    val endMonth: YearMonth? = null,
)

data class ExpensePayment(val expenseId: Long, val month: YearMonth, val paidDate: LocalDate, val amountCents: Long)

data class Settings(val openingBalanceCents: Long, val openingDate: LocalDate, val alertDays: Int)

data class MonthForecast(
    val month: YearMonth,
    val inflowCents: Long,
    val invoicesByCard: Map<Long, Long>,
    val expensesCents: Long,
    val endBalanceCents: Long,
)

data class Alert(val key: String, val kind: Kind, val title: String, val message: String) {
    enum class Kind { INVOICE_DUE, INVOICE_OVERDUE, NEGATIVE_MONTH }
}
