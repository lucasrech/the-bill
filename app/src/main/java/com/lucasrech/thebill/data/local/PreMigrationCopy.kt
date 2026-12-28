package com.lucasrech.thebill.data.local

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

/** Copia o banco antigo para `filesDir/antes-da-vN/` (N = versão nova) antes de o SQLite abri-lo. */
internal object PreMigrationCopy {
    /**
     * Não faz nada se o banco não existe, já está na versão nova ou a cópia já foi feita. Uma cópia
     * existente nunca é sobrescrita. Lança IOException se não conseguir copiar (e então não se migra).
     */
    fun run(database: File, filesDir: File, newVersion: Int) {
        val folder = "antes-da-v$newVersion"
        val target = File(filesDir, folder)
        if (target.exists() || !database.exists()) return
        // Em WAL o cabeçalho pode estar atrasado (até 0), por isso copia tudo abaixo da versão nova.
        if (headerVersion(database) >= newVersion) return

        val temporary = File(filesDir, "$folder.tmp")
        temporary.deleteRecursively()
        if (!temporary.mkdirs()) throw IOException("Não foi possível criar a cópia de segurança")
        listOf("", "-wal", "-journal")
            .map { File(database.path + it) }
            .filter { it.exists() }
            .forEach { it.copyTo(File(temporary, it.name)) }
        if (!temporary.renameTo(target)) throw IOException("Não foi possível guardar a cópia de segurança")
    }

    /** user_version: 4 bytes a partir da posição 60 do cabeçalho. Arquivo curto conta como 0. */
    private fun headerVersion(file: File): Int =
        if (file.length() < 64) 0
        else RandomAccessFile(file, "r").use {
            it.seek(60)
            it.readInt()
        }
}
