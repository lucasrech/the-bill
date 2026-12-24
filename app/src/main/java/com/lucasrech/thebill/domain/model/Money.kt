package com.lucasrech.thebill.domain.model

/** Conversão entre texto em reais e centavos. */
object Money {
    fun format(cents: Long): String {
        val sign = if (cents < 0) "-" else ""
        val abs = kotlin.math.abs(cents)
        val reais = (abs / 100).toString().reversed().chunked(3).joinToString(".").reversed()
        return "${sign}R$ $reais,${(abs % 100).toString().padStart(2, '0')}"
    }

    /** Sem o "R$", para preencher campos de texto. */
    fun plain(cents: Long): String = format(cents).replace("R$ ", "")

    /** Aceita "1234", "1.234,56", "12,5" e "12.50". Retorna null se não for um valor válido. */
    fun parse(text: String): Long? {
        var value = text.replace("R$", "").replace(" ", "")
        value = when {
            ',' in value -> value.replace(".", "").replace(',', '.')
            Regex("\\d{1,3}(\\.\\d{3})+").matches(value) -> value.replace(".", "")
            else -> value
        }
        if (!Regex("\\d{1,10}(\\.\\d{0,2})?").matches(value)) return null
        val parts = value.split('.')
        val cents = parts.getOrElse(1) { "" }.padEnd(2, '0')
        return parts[0].toLong() * 100 + cents.toLong()
    }
}
