package com.lucasrech.thebill.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Banco local. Ao mudar tabelas, subir VERSION e migrar em onUpgrade sem apagar dados. */
class Database private constructor(context: Context) : SQLiteOpenHelper(context, NAME, null, VERSION) {
    init {
        PreMigrationCopy.run(context.getDatabasePath(NAME), context.filesDir, VERSION)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    // Instalação nova e atualização passam pela mesma migração.
    override fun onCreate(db: SQLiteDatabase) {
        Schema.V1.forEach(db::execSQL)
        onUpgrade(db, 1, VERSION)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) Migrations.from1to2(db)
        if (oldVersion < 3) Migrations.from2to3(db)
    }

    companion object {
        const val NAME = "thebill.db"
        const val VERSION = 3

        @Volatile
        private var instance: Database? = null

        /**
         * A única instância do processo (telas, backup e alertas). Não fechar fora do backup:
         * quem chama close() conta com o banco reabrir sozinho no próximo uso.
         */
        fun get(context: Context): Database = instance ?: synchronized(this) {
            instance ?: Database(context.applicationContext).also { instance = it }
        }
    }
}
