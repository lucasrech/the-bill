package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.PaymentMethod
import com.lucasrech.thebill.domain.model.Receivable
import java.time.LocalDate

object SaleSchedule {
    /**
     * Recebimentos de uma venda nova (saleId 0).
     * - Dinheiro, Pix, débito: tudo no dia; [count] e [firstDue] são ignorados.
     * - Crédito: parcela i em data + i meses, já com data de entrada; [firstDue] é ignorado.
     * - Fiado: [count] parcelas mensais a partir de [firstDue], a receber.
     */
    fun receivables(
        method: PaymentMethod,
        date: LocalDate,
        totalCents: Long,
        count: Int = 1,
        firstDue: LocalDate = date,
    ): List<Receivable> {
        val installments = when (method) {
            PaymentMethod.CREDIT, PaymentMethod.STORE_CREDIT -> count
            else -> 1
        }
        require(totalCents >= installments) { "Total menor que o número de parcelas" }
        return InvoiceCalculator.split(totalCents, installments).mapIndexed { index, amount ->
            val due = when (method) {
                PaymentMethod.CREDIT -> date.plusMonths(index + 1L)
                PaymentMethod.STORE_CREDIT -> firstDue.plusMonths(index.toLong())
                else -> date
            }
            val received = if (method == PaymentMethod.STORE_CREDIT) null else due
            Receivable(0, index + 1, due, amount, received)
        }
    }
}
