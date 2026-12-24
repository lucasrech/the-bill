package com.lucasrech.thebill

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lucasrech.thebill.backup.BackupManager
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.data.repository.SqliteCardRepository
import com.lucasrech.thebill.data.repository.SqliteExpenseRepository
import com.lucasrech.thebill.data.repository.SqliteInvoiceRepository
import com.lucasrech.thebill.data.repository.SqlitePurchaseRepository
import com.lucasrech.thebill.data.repository.SqliteSaleRepository
import com.lucasrech.thebill.data.repository.SqliteSettingsRepository
import com.lucasrech.thebill.data.repository.SqliteStockRepository
import com.lucasrech.thebill.notifications.AlertScheduler
import com.lucasrech.thebill.ui.home.AppShell
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.theme.TheBillTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = Database.get(this)
        val app = AppGraph(
            cards = SqliteCardRepository(database),
            purchases = SqlitePurchaseRepository(database),
            invoices = SqliteInvoiceRepository(database),
            stock = SqliteStockRepository(database),
            sales = SqliteSaleRepository(database),
            expenses = SqliteExpenseRepository(database),
            settings = SqliteSettingsRepository(database),
        )
        val backup = BackupManager(this, database)
        setContent {
            TheBillTheme {
                AppShell(app, backup)
            }
        }
    }

    // Também ao voltar das configurações do celular, onde os avisos podem ter sido liberados.
    override fun onStart() {
        super.onStart()
        AlertScheduler.schedule(this)
    }
}
