package com.lucasrech.thebill.domain.model

/** Unidade do produto. [symbol] é o texto mostrado e gravado no banco. */
enum class ProductUnit(val symbol: String, val allowsFraction: Boolean) {
    UN("un", false),
    KG("kg", true),
    M("m", true),
    ;

    companion object {
        fun fromSymbol(symbol: String): ProductUnit = entries.firstOrNull { it.symbol == symbol } ?: UN
    }
}

/** Quantidades são `Long` em milésimos: 1 un = 1000; 1,5 kg = 1500. */
object Quantity {
    const val SCALE = 1000L
    const val MAX = 1_000_000 * SCALE

    fun of(units: Int): Long = units * SCALE

    /**
     * Aceita "2", "1,5", "1.5" e "1.000" (mil). Retorna null se for inválido, negativo, acima de [MAX],
     * com mais de 3 casas ou fracionado em unidade que só aceita inteiro. Zero é aceito.
     */
    fun parse(text: String, unit: ProductUnit): Long? {
        var value = text.replace(" ", "")
        value = when {
            ',' in value -> value.replace(".", "").replace(',', '.')
            Regex("[1-9]\\d{0,2}(\\.\\d{3})+").matches(value) -> value.replace(".", "")
            else -> value
        }
        if (!Regex("\\d{1,7}(\\.\\d{0,3})?").matches(value)) return null
        val parts = value.split('.')
        val millis = parts[0].toLong() * SCALE + parts.getOrElse(1) { "" }.padEnd(3, '0').toLong()
        return millis.takeIf { it <= MAX && isValid(it, unit) }
    }

    fun isValid(millis: Long, unit: ProductUnit): Boolean = unit.allowsFraction || millis % SCALE == 0L

    /** "2", "1,5", "1.000", "-0,25". O resultado pode ser lido de volta por [parse]. */
    fun format(millis: Long): String {
        val sign = if (millis < 0) "-" else ""
        val abs = kotlin.math.abs(millis)
        val whole = (abs / SCALE).toString().reversed().chunked(3).joinToString(".").reversed()
        val fraction = (abs % SCALE).toString().padStart(3, '0').trimEnd('0')
        return sign + whole + if (fraction.isEmpty()) "" else ",$fraction"
    }

    /** "12 un", "1,5 kg". */
    fun format(millis: Long, unit: ProductUnit): String = "${format(millis)} ${unit.symbol}"

    /** Total de linha: quantidade × preço, meio centavo arredonda para cima. */
    fun total(millis: Long, unitCents: Long): Long {
        require(millis >= 0 && unitCents >= 0) { "Quantidade e preço não podem ser negativos" }
        return millis / SCALE * unitCents + (millis % SCALE * unitCents + SCALE / 2) / SCALE
    }
}
