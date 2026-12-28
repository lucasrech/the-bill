package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.repository.InvoiceRepository
import java.time.LocalDate
import java.time.YearMonth

class SqliteInvoiceRepository(private val database: Database) : InvoiceRepository {
    override fun payments(): List<InvoicePayment> =
        database.query("SELECT * FROM invoice_payment_entries ORDER BY paid_date, id") {
            InvoicePayment(
                it.long("card_id"),
                YearMonth.parse(it.text("invoice")),
                LocalDate.ofEpochDay(it.long("paid_date")),
                it.long("amount_cents"),
                it.long("id"),
            )
        }

    override fun pay(payment: InvoicePayment) {
        database.writableDatabase.insertOrThrow("invoice_payment_entries", null, ContentValues().apply {
            put("card_id", payment.cardId)
            put("invoice", payment.invoice.toString())
            put("paid_date", payment.paidDate.toEpochDay())
            put("amount_cents", payment.amountCents)
        })
    }

    override fun unpay(paymentId: Long) {
        database.writableDatabase.delete("invoice_payment_entries", "id = ?", arrayOf(paymentId.toString()))
    }
}
