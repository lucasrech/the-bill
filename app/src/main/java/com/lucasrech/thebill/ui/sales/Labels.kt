package com.lucasrech.thebill.ui.sales

import com.lucasrech.thebill.R
import com.lucasrech.thebill.domain.model.PaymentMethod
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val PaymentMethod.label: String
    get() = when (this) {
        PaymentMethod.CASH -> "Dinheiro"
        PaymentMethod.PIX -> "Pix"
        PaymentMethod.DEBIT -> "Débito"
        PaymentMethod.CREDIT -> "Crédito"
        PaymentMethod.STORE_CREDIT -> "Fiado"
    }

internal val PaymentMethod.icon: Int
    get() = when (this) {
        PaymentMethod.CASH -> R.drawable.ic_money
        PaymentMethod.PIX -> R.drawable.ic_pix
        PaymentMethod.DEBIT, PaymentMethod.CREDIT -> R.drawable.ic_card
        PaymentMethod.STORE_CREDIT -> R.drawable.ic_calendar
    }

private val longDate = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

internal fun LocalDate.spoken(): String = format(longDate)

/** Última venda registrada, para a lista oferecer "Desfazer". */
internal object JustSold {
    var id: Long? = null
}
