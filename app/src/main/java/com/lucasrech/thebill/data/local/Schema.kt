package com.lucasrech.thebill.data.local

/**
 * SQL do banco. Cada comando fica numa string de três aspas, sem interpolação, para poder ser
 * testado fora do Android. [MIGRATE_1_2] não apaga nada: sem DROP, DELETE ou recriação de tabela.
 */
internal object Schema {
    val V1: List<String> = listOf(
        """CREATE TABLE cards(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            nickname TEXT NOT NULL,
            closing_day INTEGER NOT NULL,
            due_day INTEGER NOT NULL,
            limit_cents INTEGER NOT NULL)""",
        """CREATE TABLE purchases(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            card_id INTEGER NOT NULL REFERENCES cards(id) ON DELETE RESTRICT,
            date INTEGER NOT NULL,
            supplier TEXT NOT NULL,
            total_cents INTEGER NOT NULL)""",
        """CREATE TABLE items(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            purchase_id INTEGER NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
            name TEXT NOT NULL,
            quantity INTEGER NOT NULL,
            unit_cost_cents INTEGER NOT NULL)""",
        """CREATE TABLE installments(
            purchase_id INTEGER NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
            number INTEGER NOT NULL,
            invoice TEXT NOT NULL,
            due_date INTEGER NOT NULL,
            amount_cents INTEGER NOT NULL,
            PRIMARY KEY(purchase_id, number))""",
    )

    /** Quantidades em milésimos; min_stock 5000 = 5 unidades. */
    val MIGRATE_1_2: List<String> = listOf(
        """CREATE TABLE products(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            name_key TEXT NOT NULL UNIQUE,
            unit TEXT NOT NULL DEFAULT 'un',
            cost_cents INTEGER NOT NULL DEFAULT 0,
            price_cents INTEGER NOT NULL DEFAULT 0,
            min_stock INTEGER NOT NULL DEFAULT 5000)""",
        """ALTER TABLE items ADD COLUMN product_id INTEGER REFERENCES products(id)""",
        """UPDATE items SET quantity = quantity * 1000""",
        """CREATE INDEX idx_items_product ON items(product_id)""",
        """CREATE TABLE stock_adjustments(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            product_id INTEGER NOT NULL REFERENCES products(id) ON DELETE CASCADE,
            date INTEGER NOT NULL,
            delta INTEGER NOT NULL,
            reason TEXT NOT NULL DEFAULT '')""",
        """CREATE INDEX idx_adjustments_product ON stock_adjustments(product_id)""",
        """CREATE TABLE sales(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            date INTEGER NOT NULL,
            method TEXT NOT NULL,
            customer TEXT NOT NULL DEFAULT '',
            total_cents INTEGER NOT NULL)""",
        """CREATE TABLE sale_items(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            sale_id INTEGER NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
            product_id INTEGER NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
            name TEXT NOT NULL,
            quantity INTEGER NOT NULL,
            unit_price_cents INTEGER NOT NULL,
            unit_cost_cents INTEGER NOT NULL)""",
        """CREATE INDEX idx_sale_items_sale ON sale_items(sale_id)""",
        """CREATE INDEX idx_sale_items_product ON sale_items(product_id)""",
        """CREATE TABLE receivables(
            sale_id INTEGER NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
            number INTEGER NOT NULL,
            due_date INTEGER NOT NULL,
            amount_cents INTEGER NOT NULL,
            received_date INTEGER,
            PRIMARY KEY(sale_id, number))""",
        """CREATE TABLE invoice_payments(
            card_id INTEGER NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
            invoice TEXT NOT NULL,
            paid_date INTEGER NOT NULL,
            amount_cents INTEGER NOT NULL,
            PRIMARY KEY(card_id, invoice))""",
        """CREATE TABLE expenses(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            description TEXT NOT NULL,
            amount_cents INTEGER NOT NULL,
            first_date INTEGER NOT NULL,
            monthly INTEGER NOT NULL DEFAULT 0,
            end_month TEXT)""",
        """CREATE TABLE expense_payments(
            expense_id INTEGER NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
            month TEXT NOT NULL,
            paid_date INTEGER NOT NULL,
            amount_cents INTEGER NOT NULL,
            PRIMARY KEY(expense_id, month))""",
        """CREATE TABLE settings(key TEXT PRIMARY KEY, value INTEGER NOT NULL)""",
        """INSERT INTO settings(key, value) VALUES('opening_balance_cents', 0)""",
        """INSERT INTO settings(key, value) VALUES('alert_days', 3)""",
    )

    /** Vários pagamentos por fatura. A tabela antiga é mantida: nada é apagado. */
    val MIGRATE_2_3: List<String> = listOf(
        """CREATE TABLE invoice_payment_entries(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            card_id INTEGER NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
            invoice TEXT NOT NULL,
            paid_date INTEGER NOT NULL,
            amount_cents INTEGER NOT NULL)""",
        """INSERT INTO invoice_payment_entries(card_id, invoice, paid_date, amount_cents)
            SELECT card_id, invoice, paid_date, amount_cents FROM invoice_payments""",
    )

    /** O parâmetro é o dia da migração (epochDay). */
    const val INSERT_OPENING_DATE = """INSERT INTO settings(key, value) VALUES('opening_balance_date', ?)"""
}
