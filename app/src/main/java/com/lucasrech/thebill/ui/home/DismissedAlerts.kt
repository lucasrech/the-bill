package com.lucasrech.thebill.ui.home

import android.content.Context

/** Guarda no aparelho os avisos ocultados na tela inicial. */
internal class DismissedAlerts(context: Context) {
    private val prefs = context.getSharedPreferences("avisos_ocultos", Context.MODE_PRIVATE)

    fun all(): Set<String> = prefs.getStringSet(KEY, emptySet()).orEmpty().toSet()

    fun add(id: String) = prefs.edit().putStringSet(KEY, all() + id).apply()

    fun clear() = prefs.edit().remove(KEY).apply()

    private companion object {
        const val KEY = "ids"
    }
}
