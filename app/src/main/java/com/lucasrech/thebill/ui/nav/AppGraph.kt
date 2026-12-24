package com.lucasrech.thebill.ui.nav

import com.lucasrech.thebill.domain.repository.CardRepository
import com.lucasrech.thebill.domain.repository.ExpenseRepository
import com.lucasrech.thebill.domain.repository.InvoiceRepository
import com.lucasrech.thebill.domain.repository.PurchaseRepository
import com.lucasrech.thebill.domain.repository.SaleRepository
import com.lucasrech.thebill.domain.repository.SettingsRepository
import com.lucasrech.thebill.domain.repository.StockRepository

class AppGraph(
    val cards: CardRepository,
    val purchases: PurchaseRepository,
    val invoices: InvoiceRepository,
    val stock: StockRepository,
    val sales: SaleRepository,
    val expenses: ExpenseRepository,
    val settings: SettingsRepository,
)
