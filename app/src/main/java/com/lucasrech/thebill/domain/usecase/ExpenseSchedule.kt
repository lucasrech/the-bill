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
}
