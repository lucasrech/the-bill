package com.lucasrech.thebill.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Banco local. Ao mudar tabelas, subir VERSION e migrar em onUpgrade sem apagar dados. */
class Database(context: Context) : SQLiteOpenHelper(context, "thebill.db", null, VERSION) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE cards(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nickname TEXT NOT NULL,
                closing_day INTEGER NOT NULL,
                due_day INTEGER NOT NULL,
                limit_cents INTEGER NOT NULL)""",
        )
        db.execSQL(
            """CREATE TABLE purchases(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                card_id INTEGER NOT NULL REFERENCES cards(id) ON DELETE RESTRICT,
                date INTEGER NOT NULL,
                supplier TEXT NOT NULL,
                total_cents INTEGER NOT NULL)""",
        )
        db.execSQL(
            """CREATE TABLE items(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                purchase_id INTEGER NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
                name TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                unit_cost_cents INTEGER NOT NULL)""",
        )
        db.execSQL(
            """CREATE TABLE installments(
                purchase_id INTEGER NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
                number INTEGER NOT NULL,
                invoice TEXT NOT NULL,
                due_date INTEGER NOT NULL,
                amount_cents INTEGER NOT NULL,
                PRIMARY KEY(purchase_id, number))""",
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    private companion object {
        const val VERSION = 1
    }
}
