package com.lucasrech.thebill.domain.backup

import java.time.LocalDate

/** O backup é o próprio arquivo SQLite. Aqui ficam as conferências que não dependem do Android. */
object BackupFormat {
    const val HEADER_SIZE = 100
    private val MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    sealed interface Check {
        data class Valid(val version: Int) : Check
        data object NotBackup : Check

        /** Arquivo cortado, por exemplo cópia ou download incompleto. */
        data object Damaged : Check
        data object NewerVersion : Check
    }

    fun fileName(date: LocalDate): String = "the-bill-$date.thebill"

    /** [header] são os primeiros [HEADER_SIZE] bytes do arquivo. */
    fun check(header: ByteArray, fileSize: Long, currentVersion: Int): Check {
        if (header.size < HEADER_SIZE || !header.copyOf(MAGIC.size).contentEquals(MAGIC)) return Check.NotBackup
        val rawPageSize = number(header, 16, 2)
        val pageSize = if (rawPageSize == 1L) 65_536L else rawPageSize
        if (pageSize < 512 || pageSize and (pageSize - 1) != 0L) return Check.Damaged
        if (fileSize % pageSize != 0L) return Check.Damaged
        // O total de páginas do cabeçalho só vale quando os dois contadores são iguais.
        val pages = number(header, 28, 4)
        if (pages > 0 && number(header, 24, 4) == number(header, 92, 4) && fileSize < pages * pageSize) {
            return Check.Damaged
        }
        val version = number(header, 60, 4).toInt()
        return when {
            version < 1 -> Check.NotBackup
            version > currentVersion -> Check.NewerVersion
            else -> Check.Valid(version)
        }
    }

    private fun number(bytes: ByteArray, offset: Int, length: Int): Long =
        (offset until offset + length).fold(0L) { total, i -> (total shl 8) or (bytes[i].toLong() and 0xFF) }

    private val V1: Map<String, Set<String>> = mapOf(
        "cards" to columns("id nickname closing_day due_day limit_cents"),
        "purchases" to columns("id card_id date supplier total_cents"),
        "items" to columns("id purchase_id name quantity unit_cost_cents"),
        "installments" to columns("purchase_id number invoice due_date amount_cents"),
    )

    private val V2: Map<String, Set<String>> = V1 + mapOf(
        "items" to columns("id purchase_id name quantity unit_cost_cents product_id"),
        "products" to columns("id name name_key unit cost_cents price_cents min_stock"),
        "stock_adjustments" to columns("id product_id date delta reason"),
        "sales" to columns("id date method customer total_cents"),
        "sale_items" to columns("id sale_id product_id name quantity unit_price_cents unit_cost_cents"),
        "receivables" to columns("sale_id number due_date amount_cents received_date"),
        "invoice_payments" to columns("card_id invoice paid_date amount_cents"),
        "expenses" to columns("id description amount_cents first_date monthly end_month"),
        "expense_payments" to columns("expense_id month paid_date amount_cents"),
        "settings" to columns("key value"),
    )

    private val V3: Map<String, Set<String>> = V2 + mapOf(
        "invoice_payment_entries" to columns("id card_id invoice paid_date amount_cents"),
    )

    private fun columns(names: String): Set<String> = names.split(' ').toSet()

    /** Tabelas e colunas que um arquivo da [version] precisa ter. Ao subir a versão do banco, incluir aqui. */
    fun requiredColumns(version: Int): Map<String, Set<String>> = when (version) {
        1 -> V1
        2 -> V2
        else -> V3
    }

    /** [found] são as colunas existentes em cada tabela do arquivo. */
    fun hasRequiredColumns(version: Int, found: Map<String, Set<String>>): Boolean =
        requiredColumns(version).all { (table, needed) -> found[table].orEmpty().containsAll(needed) }
}
