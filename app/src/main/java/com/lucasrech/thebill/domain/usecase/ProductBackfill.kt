package com.lucasrech.thebill.domain.usecase

import java.time.LocalDate

/** Agrupa os itens da versão 1 (só texto) em produtos. */
object ProductBackfill {
    data class LegacyItem(
        val itemId: Long,
        val purchaseId: Long,
        val date: LocalDate,
        val name: String,
        val unitCostCents: Long,
    )

    /** Grafia e custo vêm da compra mais recente do grupo. */
    data class Group(val name: String, val key: String, val costCents: Long, val itemIds: List<Long>)

    fun group(items: List<LegacyItem>): List<Group> =
        items.groupBy { ProductName.key(it.name) }.map { (key, group) ->
            val latest = group.maxWith(compareBy({ it.date }, { it.purchaseId }, { it.itemId }))
            Group(ProductName.clean(latest.name), key, latest.unitCostCents, group.map { it.itemId })
        }
}
