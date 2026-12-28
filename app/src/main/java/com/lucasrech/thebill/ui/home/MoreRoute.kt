package com.lucasrech.thebill.ui.home

import androidx.compose.runtime.Composable
import com.lucasrech.thebill.ui.common.ItemCard
import com.lucasrech.thebill.ui.common.ScreenList
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen

@Composable
internal fun MoreRoute(nav: Navigator) {
    ScreenList("Mais") {
        item { ItemCard("Vendas", "Registrar vendas e fiado", onClick = { nav.go(Screen.Sales) }) }
        item { ItemCard("Caixa", "12 meses, faturas e despesas", onClick = { nav.go(Screen.CashFlow) }) }
        item { ItemCard("Relatório de balanço", "Balanço por período em PDF", onClick = { nav.go(Screen.Report) }) }
        item { ItemCard("Cartões", "Cadastrar e editar", onClick = { nav.go(Screen.Cards) }) }
        item { ItemCard("Ajustes e backup", "Avisos e cópia dos dados", onClick = { nav.go(Screen.Settings) }) }
    }
}
