package com.lucasrech.thebill.ui.home

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import com.lucasrech.thebill.backup.BackupManager
import com.lucasrech.thebill.ui.calendar.CalendarRoute
import com.lucasrech.thebill.ui.cards.CardEditRoute
import com.lucasrech.thebill.ui.cards.CardsRoute
import com.lucasrech.thebill.ui.cashflow.CashFlowRoute
import com.lucasrech.thebill.ui.cashflow.ExpenseEditRoute
import com.lucasrech.thebill.ui.cashflow.ExpensesRoute
import com.lucasrech.thebill.ui.common.AppTopBar
import com.lucasrech.thebill.ui.common.NavLabel
import com.lucasrech.thebill.ui.invoices.InvoiceDetailRoute
import com.lucasrech.thebill.ui.invoices.InvoicesRoute
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import com.lucasrech.thebill.ui.purchases.PurchaseDetailRoute
import com.lucasrech.thebill.ui.purchases.PurchaseEditRoute
import com.lucasrech.thebill.ui.purchases.PurchasesRoute
import com.lucasrech.thebill.ui.report.ReportRoute
import com.lucasrech.thebill.ui.sales.SaleDetailRoute
import com.lucasrech.thebill.ui.sales.SaleNewRoute
import com.lucasrech.thebill.ui.sales.SalesRoute
import com.lucasrech.thebill.ui.settings.SettingsRoute
import com.lucasrech.thebill.ui.stock.ProductEditRoute
import com.lucasrech.thebill.ui.stock.StockRoute

private class Destination(val screen: Screen, val label: String, @DrawableRes val icon: Int)

private val destinations = listOf(
    Destination(Screen.Home, "Início", R.drawable.ic_home),
    Destination(Screen.Calendar, "Calendário", R.drawable.ic_calendar),
    Destination(Screen.Purchases, "Compras", R.drawable.ic_purchases),
    Destination(Screen.Stock, "Produtos", R.drawable.ic_products),
    Destination(Screen.More, "Mais", R.drawable.ic_more),
)

/** Barra inferior nas telas raiz e a tela do topo da pilha. */
@Composable
fun AppShell(app: AppGraph, backup: BackupManager) {
    val nav = rememberSaveable(saver = StackNavigator.saver) { StackNavigator() }
    val holder = rememberSaveableStateHolder()
    nav.discardState = { holder.removeState(it) }

    // Antes do conteúdo: o BackHandler de um formulário alterado, registrado depois, tem prioridade.
    BackHandler(enabled = nav.canGoBack) { nav.back() }

    val current = nav.current
    Scaffold(
        bottomBar = {
            if (current.screen.isRoot) {
                NavigationBar {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = current.screen == destination.screen,
                            onClick = { nav.go(destination.screen) },
                            icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                            label = { NavLabel(destination.label) },
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        // Os insets consumidos aqui não são somados de novo pelas telas.
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).statusBarsPadding()) {
            holder.SaveableStateProvider(current.key) {
                Content(current.screen, app, nav, backup)
            }
        }
    }
}

@Composable
private fun Content(screen: Screen, app: AppGraph, nav: Navigator, backup: BackupManager) {
    when (screen) {
        is Screen.Home -> HomeRoute(screen, app, nav, backup)
        is Screen.Calendar -> CalendarRoute(screen, app, nav)
        is Screen.More -> MoreRoute(nav)
        is Screen.Report -> ReportRoute(screen, app, nav)
        is Screen.Sales -> Box(Modifier.fillMaxSize().navigationBarsPadding()) { SalesRoute(screen, app, nav) }
        is Screen.Purchases -> PurchasesRoute(screen, app, nav)
        is Screen.Stock -> StockRoute(screen, app, nav)
        is Screen.CashFlow -> Box(Modifier.fillMaxSize().navigationBarsPadding()) {
            CashFlowRoute(screen, app, nav)
        }
        is Screen.Cards -> CardsRoute(screen, app, nav)
        is Screen.CardEdit -> CardEditRoute(screen, app, nav)
        is Screen.PurchaseDetail -> PurchaseDetailRoute(screen, app, nav)
        is Screen.PurchaseEdit -> PurchaseEditRoute(screen, app, nav)
        // InvoicesRoute é o miolo da aba do Caixa; sozinha, precisa de título e "Voltar".
        is Screen.Invoices -> Column(Modifier.fillMaxSize()) {
            AppTopBar("Faturas", Modifier.padding(horizontal = 16.dp), onBack = { nav.back() })
            Box(Modifier.weight(1f).fillMaxWidth()) { InvoicesRoute(screen, app, nav) }
        }
        is Screen.InvoiceDetail -> InvoiceDetailRoute(screen, app, nav)
        is Screen.ProductEdit -> ProductEditRoute(screen, app, nav)
        is Screen.SaleDetail -> SaleDetailRoute(screen, app, nav)
        is Screen.SaleNew -> SaleNewRoute(screen, app, nav)
        is Screen.Expenses -> ExpensesRoute(screen, app, nav)
        is Screen.ExpenseEdit -> ExpenseEditRoute(screen, app, nav)
        is Screen.Settings -> SettingsRoute(screen, app, nav, backup)
    }
}
