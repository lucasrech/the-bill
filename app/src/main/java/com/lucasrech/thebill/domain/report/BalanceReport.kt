package com.lucasrech.thebill.domain.report

import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.ExpensePayment
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.Quantity
import com.lucasrech.thebill.domain.model.Sale
import com.lucasrech.thebill.domain.model.StockLevel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CardMonth(val name: String, val invoiceCents: Long, val openCents: Long)

data class MonthBalance(
    val month: YearMonth,
    val salesByMethod: Map<PaymentMethod, Long>,
    val costOfSalesCents: Long,
    val receivedCents: Long,
    val invoicesPaidCents: Long,
    val expensesPaidCents: Long,
    val purchasesCents: Long,
    val cards: List<CardMonth>,
    val otherPurchasesCents: Long = 0,
) {
    val salesCents: Long get() = salesByMethod.values.sum()
    val grossProfitCents: Long get() = salesCents - costOfSalesCents
    /** Dinheiro que entrou menos o que saiu no mês. */
    val cashResultCents: Long get() = receivedCents - invoicesPaidCents - expensesPaidCents - otherPurchasesCents
}

/** Situação no momento em que o relatório é gerado. */
data class Position(val cardsOpenCents: Long, val storeCreditCents: Long, val stockCostCents: Long)

data class BalanceReport(val months: List<MonthBalance>, val position: Position, val generatedOn: LocalDate) {
    val salesCents: Long get() = months.sumOf { it.salesCents }
    val grossProfitCents: Long get() = months.sumOf { it.grossProfitCents }
    val receivedCents: Long get() = months.sumOf { it.receivedCents }
    val invoicesPaidCents: Long get() = months.sumOf { it.invoicesPaidCents }
    val expensesPaidCents: Long get() = months.sumOf { it.expensesPaidCents }
    val otherPurchasesCents: Long get() = months.sumOf { it.otherPurchasesCents }
    val cashResultCents: Long get() = months.sumOf { it.cashResultCents }
}

/** Linha do documento. [value] vazio para textos e títulos. */
data class ReportLine(val label: String, val value: String = "", val heading: Boolean = false)

object BalanceReports {
    const val MAX_MONTHS = 24

    private val ptBr = Locale.forLanguageTag("pt-BR")
    private val methodNames = mapOf(
        PaymentMethod.CASH to "Dinheiro",
        PaymentMethod.PIX to "Pix",
        PaymentMethod.DEBIT to "Débito",
        PaymentMethod.CREDIT to "Crédito",
        PaymentMethod.STORE_CREDIT to "Fiado",
    )

    fun monthName(month: YearMonth): String =
        month.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", ptBr)).replaceFirstChar { it.titlecase(ptBr) }

    fun period(from: YearMonth, to: YearMonth): String =
        if (from == to) monthName(from) else "${monthName(from)} a ${monthName(to)}"

    fun build(
        from: YearMonth,
        to: YearMonth,
        today: LocalDate,
        cards: List<Card>,
        purchases: List<Purchase>,
        invoices: List<Invoice>,
        invoicePayments: List<InvoicePayment>,
        sales: List<Sale>,
        expensePayments: List<ExpensePayment>,
        stock: List<StockLevel>,
    ): BalanceReport {
        require(from <= to) { "O mês inicial é depois do final." }
        require(from.plusMonths(MAX_MONTHS - 1L) >= to) { "Escolha no máximo $MAX_MONTHS meses." }
        val names = cards.associate { it.id to it.nickname }
        val months = generateSequence(from) { it.plusMonths(1) }.takeWhile { it <= to }.map { month ->
            fun LocalDate.inMonth() = YearMonth.from(this) == month
            val ofMonth = sales.filter { it.date.inMonth() }
            MonthBalance(
                month = month,
                salesByMethod = ofMonth.groupBy { it.method }.mapValues { e -> e.value.sumOf { it.totalCents } },
                costOfSalesCents = ofMonth.sumOf { sale ->
                    sale.items.sumOf { Quantity.total(it.quantity, it.unitCostCents) }
                },
                // Crédito já vem com data futura preenchida: só conta o que já caiu.
                receivedCents = sales.flatMap { it.receivables }
                    .filter { part -> part.receivedDate?.let { it.inMonth() && it <= today } == true }
                    .sumOf { it.amountCents },
                invoicesPaidCents = invoicePayments.filter { it.paidDate.inMonth() }.sumOf { it.amountCents },
                expensesPaidCents = expensePayments.filter { it.paidDate.inMonth() }.sumOf { it.amountCents },
                purchasesCents = purchases.filter { it.cardId != OTHER_PAYMENT_ID && it.date.inMonth() }
                    .sumOf { it.totalCents },
                otherPurchasesCents = purchases
                    .filter { it.cardId == OTHER_PAYMENT_ID && it.date.inMonth() && it.date <= today }
                    .sumOf { it.totalCents },
                cards = invoices.filter { it.month == month }
                    .map { CardMonth(names[it.cardId].orEmpty(), it.totalCents, it.openCents) }
                    .sortedBy { it.name },
            )
        }.toList()
        val position = Position(
            cardsOpenCents = invoices.sumOf { it.openCents },
            storeCreditCents = sales.filter { it.method == PaymentMethod.STORE_CREDIT }
                .flatMap { it.receivables }
                .filter { it.receivedDate == null }
                .sumOf { it.amountCents },
            stockCostCents = stock.filter { it.quantity > 0 }
                .sumOf { Quantity.total(it.quantity, it.product.costCents) },
        )
        return BalanceReport(months, position, today)
    }

    fun lines(report: BalanceReport): List<ReportLine> = buildList {
        fun money(label: String, cents: Long) = add(ReportLine(label, Money.format(cents)))
        fun heading(text: String) = add(ReportLine(text, heading = true))

        add(ReportLine("Período: ${period(report.months.first().month, report.months.last().month)}"))
        add(ReportLine("Gerado em ${report.generatedOn.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}"))

        heading("Resumo do período")
        money("Vendas", report.salesCents)
        money("Lucro bruto (vendas menos custo)", report.grossProfitCents)
        money("Recebido", report.receivedCents)
        money("Faturas de cartão pagas", report.invoicesPaidCents)
        money("Despesas pagas", report.expensesPaidCents)
        money("Compras fora do cartão", report.otherPurchasesCents)
        money("Saldo do período (entradas menos saídas)", report.cashResultCents)

        report.months.forEach { month ->
            heading(monthName(month.month))
            money("Vendas", month.salesCents)
            PaymentMethod.entries.forEach { method ->
                month.salesByMethod[method]?.let { money("   ${methodNames.getValue(method)}", it) }
            }
            money("Custo das mercadorias vendidas", month.costOfSalesCents)
            money("Lucro bruto", month.grossProfitCents)
            money("Recebido", month.receivedCents)
            money("Faturas pagas", month.invoicesPaidCents)
            money("Despesas pagas", month.expensesPaidCents)
            money("Compras fora do cartão", month.otherPurchasesCents)
            money("Saldo do mês", month.cashResultCents)
            money("Compras no cartão feitas no mês", month.purchasesCents)
            month.cards.forEach {
                val situation = if (it.openCents == 0L) "paga" else "em aberto ${Money.format(it.openCents)}"
                money("   Fatura ${it.name} ($situation)", it.invoiceCents)
            }
        }

        heading("Posição na data do relatório")
        money("Em aberto nos cartões (todas as parcelas)", report.position.cardsOpenCents)
        if (report.position.storeCreditCents > 0) {
            money("Fiado a receber", report.position.storeCreditCents)
        }
        money("Estoque a preço de custo", report.position.stockCostCents)
    }
}
