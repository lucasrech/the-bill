package com.lucasrech.thebill.data.repository

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.lucasrech.thebill.data.local.Database

internal fun <T> Database.query(sql: String, vararg args: Any, map: (Cursor) -> T): List<T> =
    readableDatabase.rawQuery(sql, args.map { it.toString() }.toTypedArray()).use { cursor ->
        buildList { while (cursor.moveToNext()) add(map(cursor)) }
    }

internal fun <T> Database.transaction(block: (SQLiteDatabase) -> T): T {
    val db = writableDatabase
    db.beginTransaction()
    try {
        val result = block(db)
        db.setTransactionSuccessful()
        return result
    } finally {
        db.endTransaction()
    }
}

internal fun Cursor.long(column: String) = getLong(getColumnIndexOrThrow(column))
internal fun Cursor.int(column: String) = getInt(getColumnIndexOrThrow(column))
internal fun Cursor.text(column: String): String = getString(getColumnIndexOrThrow(column))
internal fun Cursor.longOrNull(column: String): Long? =
    getColumnIndexOrThrow(column).let { if (isNull(it)) null else getLong(it) }

internal fun Cursor.textOrNull(column: String): String? =
    getColumnIndexOrThrow(column).let { if (isNull(it)) null else getString(it) }
