package com.lucasrech.thebill.domain.usecase

import com.lucasrech.thebill.domain.model.Alert

/** Avisos ocultados pelo dono na tela inicial. */
object AlertDismissal {
    /** Inclui o texto: se o valor ou a situação mudar, o aviso volta a aparecer. */
    fun id(alert: Alert): String = "${alert.key}|${alert.message}"

    fun visible(alerts: List<Alert>, dismissed: Set<String>): List<Alert> =
        alerts.filter { id(it) !in dismissed }
}
