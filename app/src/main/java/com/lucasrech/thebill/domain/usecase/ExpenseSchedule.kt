package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Expense
import java.time.LocalDate
import java.time.YearMonth

object ExpenseSchedule {
    /** Ocorrências (mês, vencimento) da primeira até [until]. Dia 31 vira o último dia nos meses curtos. */
    fun occurrences(expense: Expense, until: YearMonth): List<Pair<YearMonth, LocalDate>> {
        val first = YearMonth.from(expense.firstDate)
        if (!expense.monthly) return if (first > until) emptyList() else listOf(first to expense.firstDate)
        val last = expense.endMonth?.let { minOf(it, until) } ?: until
        return generateSequence(first) { it.plusMonths(1) }
            .takeWhile { it <= last }
            .map { it to it.atDay(minOf(expense.firstDate.dayOfMonth, it.lengthOfMonth())) }
            .toList()
    }

    /**
     * Registros que passam a valer de [from] em diante ("a partir de um mês"). Se o dia não existe em
     * [from] (ex.: 31 em abril), esse mês vira uma despesa avulsa no último dia e a repetição começa no
     * mês seguinte, para o dia não encolher de vez.
     */
    fun startingAt(changed: Expense, from: YearMonth): List<Expense> {
        val day = changed.firstDate.dayOfMonth
        if (day <= from.lengthOfMonth()) return listOf(changed.copy(id = 0, firstDate = from.atDay(day)))
        val single = changed.copy(id = 0, firstDate = from.atEndOfMonth(), monthly = false, endMonth = null)
        val next = from.plusMonths(1)
        if (changed.endMonth?.let { it < next } == true) return listOf(single)
        return listOf(single, changed.copy(id = 0, firstDate = next.atDay(day)))
    }
}
