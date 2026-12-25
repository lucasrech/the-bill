package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.backup.AlertPlan
import com.lucasrech.thebill.domain.backup.BackupFormat
import com.lucasrech.thebill.domain.backup.BackupFormat.Check
import com.lucasrech.thebill.domain.model.Alert
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    private fun header(version: Int = 2, pageSize: Int = 4096, pages: Int = 3): ByteArray {
        val bytes = ByteArray(BackupFormat.HEADER_SIZE)
        "SQLite format 3\u0000".toByteArray().copyInto(bytes)
        fun put(offset: Int, length: Int, value: Int) {
            for (i in 0 until length) bytes[offset + i] = (value shr (8 * (length - 1 - i))).toByte()
        }
        put(16, 2, pageSize)
        put(24, 4, 7)
        put(28, 4, pages)
        put(60, 4, version)
        put(92, 4, 7)
        return bytes
    }

    private fun check(header: ByteArray, size: Long = 3 * 4096L) = BackupFormat.check(header, size, 2)

    @Test fun aceitaVersoesAteAAtual() {
        assertEquals(Check.Valid(1), check(header(version = 1)))
        assertEquals(Check.Valid(2), check(header(version = 2)))
    }

    @Test fun recusaVersaoNova() = assertEquals(Check.NewerVersion, check(header(version = 3)))

    @Test fun recusaOutrosArquivos() {
        assertEquals(Check.NotBackup, check(ByteArray(0), 0))
        assertEquals(Check.NotBackup, check(ByteArray(BackupFormat.HEADER_SIZE) { 'a'.code.toByte() }))
        assertEquals(Check.NotBackup, check(header(version = 0)))
    }

    @Test fun recusaArquivoCortado() {
        assertEquals(Check.Damaged, check(header(), 2 * 4096L))
        assertEquals(Check.Damaged, check(header(), 3 * 4096L - 1))
        assertEquals(Check.Damaged, check(header(pageSize = 1000)))
    }

    @Test fun paginaDe64K() =
        assertEquals(Check.Valid(2), check(header(pageSize = 1, pages = 1), 65_536))

    @Test fun nomeDoArquivo() =
        assertEquals("the-bill-2027-01-05.thebill", BackupFormat.fileName(LocalDate.of(2027, 1, 5)))

    @Test fun exigeTabelasEColunas() {
        val full = BackupFormat.requiredColumns(2)
        assertTrue(BackupFormat.hasRequiredColumns(2, full))
        assertTrue(BackupFormat.hasRequiredColumns(1, full))
        assertFalse(BackupFormat.hasRequiredColumns(2, full - "sales"))
        assertFalse(BackupFormat.hasRequiredColumns(2, full + ("cards" to setOf("id"))))
        assertFalse(BackupFormat.hasRequiredColumns(2, BackupFormat.requiredColumns(1)))
    }

    @Test fun agendaAsNoveHoras() {
        val day = LocalDate.of(2026, 12, 31)
        assertEquals(day.atTime(9, 0), AlertPlan.nextRun(day.atTime(8, 0), null))
        assertEquals(day.atTime(10, 1), AlertPlan.nextRun(day.atTime(10, 0), day.minusDays(1)))
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), AlertPlan.nextRun(day.atTime(10, 0), day))
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), AlertPlan.nextRun(day.atTime(7, 0), day))
    }

    @Test fun naoRepeteAlertaJaNotificado() {
        val alerts = listOf("a", "b").map { Alert(it, Alert.Kind.INVOICE_DUE, it, it) }
        assertEquals(listOf("b"), AlertPlan.pending(alerts, setOf("a", "antiga")).map { it.key })
        assertEquals(setOf("a", "b"), AlertPlan.remember(alerts))
    }
}
