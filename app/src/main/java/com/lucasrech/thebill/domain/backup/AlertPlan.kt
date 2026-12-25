package com.lucasrech.thebill.domain.backup

import com.lucasrech.thebill.domain.model.Alert
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Quando conferir os alertas e quais ainda não foram notificados. */
object AlertPlan {
    val TIME: LocalTime = LocalTime.of(9, 0)

    /** Próximas 9h. Se hoje já passou das 9h e não houve conferência, daqui a um minuto. */
    fun nextRun(now: LocalDateTime, lastRun: LocalDate?): LocalDateTime {
        val today = now.toLocalDate()
        return when {
            lastRun == today -> today.plusDays(1).atTime(TIME)
            now.toLocalTime() < TIME -> today.atTime(TIME)
            else -> now.plusMinutes(1)
        }
    }

    fun pending(alerts: List<Alert>, notified: Set<String>): List<Alert> = alerts.filter { it.key !in notified }

    /** Depois de notificar: guarda só as chaves que ainda valem. */
    fun remember(alerts: List<Alert>): Set<String> = alerts.map { it.key }.toSet()
}
