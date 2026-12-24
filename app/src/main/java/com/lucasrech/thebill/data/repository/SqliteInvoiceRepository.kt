package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.InvoicePayment
import com.lucasrech.thebill.domain.repository.InvoiceRepository
import java.time.LocalDate
import java.time.YearMonth

class SqliteInvoiceRepository(private val database: Database) : InvoiceRepository {
    override fun payments(): List<InvoicePayment> = database.query("SELECT * FROM invoice_payments") {
        InvoicePayment(
            it.long("card_id"),
            YearMonth.parse(it.text("invoice")),
            LocalDate.ofEpochDay(it.long("paid_date")),
            it.long("amount_cents"),
        )
    }

    override fun pay(payment: InvoicePayment) {
        database.writableDatabase.insertWithOnConflict("invoice_payments", null, ContentValues().apply {
            put("card_id", payment.cardId)
            put("invoice", payment.invoice.toString())
            put("paid_date", payment.paidDate.toEpochDay())
            put("amount_cents", payment.amountCents)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun unpay(cardId: Long, invoice: YearMonth) {
        database.writableDatabase.delete(
            "invoice_payments", "card_id = ? AND invoice = ?", arrayOf(cardId.toString(), invoice.toString()),
        )
    }
}
