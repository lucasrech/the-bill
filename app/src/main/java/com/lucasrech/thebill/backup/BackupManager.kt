package com.lucasrech.thebill.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.data.repository.SqliteCardRepository
import com.lucasrech.thebill.data.repository.SqliteExpenseRepository
import com.lucasrech.thebill.data.repository.SqliteInvoiceRepository
import com.lucasrech.thebill.data.repository.SqlitePurchaseRepository
import com.lucasrech.thebill.data.repository.SqliteSaleRepository
import com.lucasrech.thebill.data.repository.SqliteSettingsRepository
import com.lucasrech.thebill.data.repository.SqliteStockRepository
import com.lucasrech.thebill.domain.backup.BackupFormat
import com.lucasrech.thebill.notifications.AlertScheduler
import com.lucasrech.thebill.ui.home.DismissedAlerts
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [message] pode ser mostrada ao usuário. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Quantos registros há no arquivo escolhido. */
data class BackupSummary(val cards: Int, val purchases: Int, val products: Int, val sales: Int)

/**
 * Salvar e restaurar o banco inteiro. Chamar da thread principal: tudo que mexe no banco em uso roda
 * nela, sem concorrência com as telas; só a leitura e a escrita do arquivo escolhido vão para outra.
 */
class BackupManager(context: Context, private val database: Database) {
    private val context = context.applicationContext
    private val preferences = this.context.getSharedPreferences("backup", Context.MODE_PRIVATE)

    private val current: File get() = context.getDatabasePath(Database.NAME)

    /** Na pasta do banco, para a troca ser um rename atômico. */
    private val candidate: File get() = File(current.path + ".restaurar")

    /** Banco que estava em uso antes da última restauração. */
    private val previous: File get() = File(current.path + ".bak")

    fun lastBackup(): LocalDate? =
        preferences.getLong(LAST_BACKUP, NEVER).takeIf { it != NEVER }?.let(LocalDate::ofEpochDay)

    /**
     * Apaga tudo o que o app guarda no aparelho, como numa instalação nova. Os arquivos de backup
     * que o usuário salvou ficam fora do app e continuam lá.
     */
    fun eraseAll() {
        AlertScheduler.reset(context)
        database.close()
        context.deleteDatabase(Database.NAME)
        listOf(candidate, previous, File(previous.path + ".tmp"), File(current.path + ".voltar"))
            .forEach { it.delete() }
        context.filesDir.listFiles().orEmpty()
            .filter { it.name.startsWith("antes-da-v") }
            .forEach { it.deleteRecursively() }
        context.cacheDir.listFiles().orEmpty().forEach { it.deleteRecursively() }
        preferences.edit().clear().apply()
        DismissedAlerts(context).clear()
    }

    suspend fun export(uri: Uri) {
        val snapshot = File(context.cacheDir, "backup.tmp")
        try {
            closeDatabase()
            copy(current.inputStream(), snapshot)
            validHeader(snapshot)
            withContext(Dispatchers.IO) {
                val output = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw BackupException(EXPORT_FAILED)
                output.use { out -> snapshot.inputStream().use { it.copyTo(out) } }
            }
            preferences.edit().putLong(LAST_BACKUP, LocalDate.now().toEpochDay()).apply()
        } finally {
            snapshot.delete()
        }
    }

    /** Copia o arquivo escolhido e confere. Não toca nos dados atuais. */
    suspend fun prepareRestore(uri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        try {
            discardRestore()
            candidate.parentFile?.mkdirs()
            val input = context.contentResolver.openInputStream(uri) ?: throw BackupException(INVALID)
            copy(input, candidate)
            inspect(candidate)
        } catch (e: Throwable) {
            discardRestore()
            throw e
        }
    }

    fun discardRestore() {
        candidate.delete()
        deleteSidecars(candidate)
    }

    /**
     * Troca o banco pelo arquivo de [prepareRestore]. Se algo falhar, os dados atuais continuam:
     * o banco só é substituído por um rename e volta da cópia se o novo não puder ser lido.
     */
    fun restore() {
        if (!candidate.exists()) throw BackupException("Escolha o arquivo de novo. Nada foi alterado.")
        try {
            val expected = inspect(candidate)
            closeDatabase()
            keepPrevious()
            deleteSidecars(current)
            if (!candidate.renameTo(current)) throw BackupException(RESTORE_FAILED)
            try {
                // Abrir migra um backup antigo; ler tudo pega dados que o app não entende.
                readEverything()
                check(SqliteCardRepository(database).cards().size == expected.cards)
                check(SqlitePurchaseRepository(database).purchases().size == expected.purchases)
            } catch (e: Throwable) {
                rollback()
                throw BackupException(RESTORE_FAILED, e)
            }
        } finally {
            discardRestore()
        }
    }

    private fun readEverything() {
        SqliteCardRepository(database).cards()
        SqlitePurchaseRepository(database).purchases()
        SqliteInvoiceRepository(database).payments()
        SqliteStockRepository(database).levels()
        SqliteSaleRepository(database).sales()
        SqliteExpenseRepository(database).run {
            expenses()
            payments()
        }
        SqliteSettingsRepository(database).settings()
    }

    private fun keepPrevious() {
        val temporary = File(previous.path + ".tmp")
        copy(current.inputStream(), temporary)
        if (!temporary.renameTo(previous)) throw BackupException(RESTORE_FAILED)
    }

    private fun rollback() {
        database.close()
        val temporary = File(current.path + ".voltar")
        copy(previous.inputStream(), temporary)
        deleteSidecars(current)
        if (!temporary.renameTo(current)) throw BackupException("Não foi possível voltar os dados. Feche o app.")
    }

    /** Passa tudo do WAL para o arquivo principal e fecha. O banco reabre sozinho no próximo uso. */
    private fun closeDatabase() {
        checkpoint(database.writableDatabase)
        database.close()
        if (File(current.path + "-wal").length() > 0) throw BackupException(BUSY)
    }

    private fun checkpoint(db: SQLiteDatabase) {
        val busy = db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() && it.getInt(0) != 0 }
        if (busy) throw BackupException(BUSY)
    }

    private fun validHeader(file: File): Int {
        val header = ByteArray(BackupFormat.HEADER_SIZE)
        val read = file.inputStream().use { input ->
            var total = 0
            while (total < header.size) {
                val count = input.read(header, total, header.size - total)
                if (count < 0) break
                total += count
            }
            total
        }
        return when (val result = BackupFormat.check(header.copyOf(read), file.length(), Database.VERSION)) {
            is BackupFormat.Check.Valid -> result.version
            BackupFormat.Check.NewerVersion ->
                throw BackupException("Este backup é de uma versão mais nova. Atualize o app. Nada foi alterado.")
            BackupFormat.Check.Damaged ->
                throw BackupException("O arquivo está incompleto ou danificado. Nada foi alterado.")
            BackupFormat.Check.NotBackup -> throw BackupException(INVALID)
        }
    }

    private fun inspect(file: File): BackupSummary {
        val version = validHeader(file)
        try {
            // O tratador padrão apaga arquivos corrompidos; aqui só queremos recusar.
            val db = SQLiteDatabase.openDatabase(
                file.path,
                null,
                SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            ) { throw BackupException(INVALID) }
            val summary = db.use {
                val integrity = db.rawQuery("PRAGMA integrity_check", null)
                    .use { c -> if (c.moveToFirst()) c.getString(0) else "" }
                if (integrity != "ok") throw BackupException(INVALID)
                if (db.rawQuery("PRAGMA foreign_key_check", null).use { c -> c.moveToFirst() }) {
                    throw BackupException(INVALID)
                }
                val columns = BackupFormat.requiredColumns(version).keys.associateWith { table ->
                    db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                        buildSet { while (c.moveToNext()) add(c.getString(c.getColumnIndexOrThrow("name"))) }
                    }
                }
                if (!BackupFormat.hasRequiredColumns(version, columns)) throw BackupException(INVALID)

                fun count(table: String): Int =
                    if (table.substringBefore(' ') !in columns) 0
                    else db.rawQuery("SELECT COUNT(*) FROM $table", null).use { c ->
                        c.moveToFirst()
                        c.getInt(0)
                    }
                val result = BackupSummary(count("cards WHERE id > 0"), count("purchases"), count("products"), count("sales"))
                checkpoint(db)
                result
            }
            if (File(file.path + "-wal").length() > 0) throw BackupException(INVALID)
            deleteSidecars(file)
            return summary
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            throw BackupException(INVALID, e)
        }
    }

    private fun copy(input: InputStream, target: File) {
        input.use { source ->
            FileOutputStream(target).use { output ->
                source.copyTo(output)
                output.fd.sync()
            }
        }
    }

    private fun deleteSidecars(file: File) {
        listOf("-wal", "-shm", "-journal").map { File(file.path + it) }.forEach {
            if (it.exists() && !it.delete()) throw BackupException(RESTORE_FAILED)
        }
    }

    private companion object {
        const val LAST_BACKUP = "last_backup_day"
        const val NEVER = Long.MIN_VALUE
        const val INVALID = "Este arquivo não é um backup do Balcão. Nada foi alterado."
        const val EXPORT_FAILED = "O backup não foi salvo. Tente outra pasta."
        const val RESTORE_FAILED = "Não foi possível restaurar. Seus dados continuam como antes."
        const val BUSY = "O banco está ocupado. Feche o app, abra e tente de novo."
    }
}
