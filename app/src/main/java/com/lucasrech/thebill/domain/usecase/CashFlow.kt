package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Expense
import com.lucasrech.thebill.domain.model.ExpensePayment
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.MonthForecast
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.model.Settings
import java.time.LocalDate
import java.time.YearMonth

object CashFlow {
    /** Data sugerida ao marcar como pago: o vencimento se já passou, senão hoje. */
    fun suggestedPaymentDate(dueDate: LocalDate, today: LocalDate): LocalDate = minOf(dueDate, today)

    /**
     * Saldo a gravar quando o usuário informa [informedCents] na data [date]. Para hoje, o valor é o que
     * ele tem agora, então o que já foi lançado hoje é descontado para não contar duas vezes. Para um dia
     * anterior, o valor é o do começo daquele dia.
     */
    fun openingFor(
        informedCents: Long,
        date: LocalDate,
        today: LocalDate,
        payments: List<InvoicePayment>,
        sales: List<Sale>,
        expensePayments: List<ExpensePayment>,
        purchases: List<Purchase> = emptyList(),
    ): Long =
        if (date != today) informedCents
        else informedCents -
            currentBalance(today, Settings(0, today, 0), payments, sales, expensePayments, purchases)

    /** Saldo inicial + realizado entre a data do saldo inicial e hoje. */
    fun currentBalance(
        today: LocalDate,
        settings: Settings,
        payments: List<InvoicePayment>,
        sales: List<Sale>,
        expensePayments: List<ExpensePayment>,
        purchases: List<Purchase> = emptyList(),
    ): Long {
        fun counts(date: LocalDate) = date >= settings.openingDate && date <= today
        val received = sales.flatMap { it.receivables }
            .filter { it.receivedDate != null && counts(it.receivedDate) }
            .sumOf { it.amountCents }
        val invoices = payments.filter { counts(it.paidDate) }.sumOf { it.amountCents }
        val expenses = expensePayments.filter { counts(it.paidDate) }.sumOf { it.amountCents }
        val outside = purchases.filter { it.cardId == OTHER_PAYMENT_ID && counts(it.date) }.sumOf { it.totalCents }
        return settings.openingBalanceCents + received - invoices - expenses - outside
    }

    /**
     * Previsão a partir do mês de hoje, só com o que está pendente (ou pago com data futura).
     * Fatura e despesa atrasadas entram no mês atual; fiado atrasado não entra.
     */
    fun forecast(
        today: LocalDate,
        settings: Settings,
        invoices: List<Invoice>,
        payments: List<InvoicePayment>,
        sales: List<Sale>,
        expenses: List<Expense>,
        expensePayments: List<ExpensePayment>,
        purchases: List<Purchase> = emptyList(),
        months: Int = 12,
    ): List<MonthForecast> {
        val current = YearMonth.from(today)
        val last = current.plusMonths(months - 1L)

        val inflows = sales.flatMap { it.receivables }.mapNotNull { part ->
            val date = part.receivedDate
            when {
                date != null -> if (date > today) YearMonth.from(date) to part.amountCents else null
                part.dueDate >= today -> YearMonth.from(part.dueDate) to part.amountCents
                else -> null
            }
        }.groupBy({ it.first }, { it.second })

        val cardOutflows = invoices.filter { it.openCents > 0 }
            .map { Triple(maxOf(YearMonth.from(it.dueDate), current), it.cardId, it.openCents) } +
            payments.filter { it.paidDate > today }
                .map { Triple(YearMonth.from(it.paidDate), it.cardId, it.amountCents) }
        val cardsByMonth = cardOutflows.groupBy { it.first }

        val paid = expensePayments.map { it.expenseId to it.month }.toSet()
        val expenseOutflows = expenses.flatMap { expense ->
            ExpenseSchedule.occurrences(expense, last)
                .filter { (month, _) -> expense.id to month !in paid }
                .map { (_, due) -> maxOf(YearMonth.from(due), current) to expense.amountCents }
        } + expensePayments.filter { it.paidDate > today }
            .map { YearMonth.from(it.paidDate) to it.amountCents } +
            // Compra fora do cartão com data futura.
            purchases.filter { it.cardId == OTHER_PAYMENT_ID && it.date > today }
                .map { YearMonth.from(it.date) to it.totalCents }
        val expensesByMonth = expenseOutflows.groupBy({ it.first }, { it.second })

        var balance = currentBalance(today, settings, payments, sales, expensePayments, purchases)
        return List(months) { index ->
            val month = current.plusMonths(index.toLong())
            val inflow = inflows[month].orEmpty().sum()
            val byCard = cardsByMonth[month].orEmpty()
                .groupBy({ it.second }, { it.third })
                .mapValues { it.value.sum() }
            val other = expensesByMonth[month].orEmpty().sum()
            balance += inflow - byCard.values.sum() - other
            MonthForecast(month, inflow, byCard, other, balance)
        }
    }
}
