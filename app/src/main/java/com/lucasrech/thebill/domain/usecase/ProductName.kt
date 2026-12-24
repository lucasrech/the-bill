package com.lucasrech.thebill.domain.usecase

import java.text.Normalizer
import java.util.Locale

object ProductName {
    private val spaces = Regex("[\\s\\u00A0]+")
    private val accents = Regex("\\p{Mn}+")

    /** Nome para mostrar e gravar: sem espaços sobrando. */
    fun clean(name: String): String = name.replace(spaces, " ").trim()

    /** Chave de comparação: também ignora maiúsculas e acentos. */
    fun key(name: String): String =
        Normalizer.normalize(clean(name), Normalizer.Form.NFD).replace(accents, "").lowercase(Locale.ROOT)
}
