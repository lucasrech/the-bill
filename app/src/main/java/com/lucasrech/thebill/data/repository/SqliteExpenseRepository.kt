package com.lucasrech.thebill.data.repository

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.model.Expense
import com.lucasrech.thebill.domain.model.ExpensePayment
import com.lucasrech.thebill.domain.repository.ExpenseRepository
import java.time.LocalDate
import java.time.YearMonth

class SqliteExpenseRepository(private val database: Database) : ExpenseRepository {
    override fun expenses(): List<Expense> =
        database.query("SELECT * FROM expenses ORDER BY first_date, id") {
            Expense(
                id = it.long("id"),
                description = it.text("description"),
                amountCents = it.long("amount_cents"),
                firstDate = LocalDate.ofEpochDay(it.long("first_date")),
                monthly = it.int("monthly") != 0,
                endMonth = it.textOrNull("end_month")?.let(YearMonth::parse),
            )
        }

    override fun payments(): List<ExpensePayment> = database.query("SELECT * FROM expense_payments") {
        ExpensePayment(
            it.long("expense_id"),
            YearMonth.parse(it.text("month")),
            LocalDate.ofEpochDay(it.long("paid_date")),
            it.long("amount_cents"),
        )
    }

    override fun save(expense: Expense) {
        val values = ContentValues().apply {
            put("description", expense.description)
            put("amount_cents", expense.amountCents)
            put("first_date", expense.firstDate.toEpochDay())
            put("monthly", if (expense.monthly) 1 else 0)
            put("end_month", expense.endMonth?.toString())
        }
        val db = database.writableDatabase
        // update, e não replace: replace apagaria os pagamentos em cascata.
        if (expense.id == 0L) db.insertOrThrow("expenses", null, values)
        else db.update("expenses", values, "id = ?", arrayOf(expense.id.toString()))
    }

    override fun delete(id: Long) {
        database.writableDatabase.delete("expenses", "id = ?", arrayOf(id.toString()))
    }

    override fun pay(payment: ExpensePayment) {
        database.writableDatabase.insertWithOnConflict("expense_payments", null, ContentValues().apply {
            put("expense_id", payment.expenseId)
            put("month", payment.month.toString())
            put("paid_date", payment.paidDate.toEpochDay())
            put("amount_cents", payment.amountCents)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun unpay(expenseId: Long, month: YearMonth) {
        database.writableDatabase.delete(
            "expense_payments", "expense_id = ? AND month = ?", arrayOf(expenseId.toString(), month.toString()),
        )
    }
}
