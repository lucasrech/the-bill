package com.lucasrech.thebill.ui.report

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.lucasrech.thebill.domain.report.BalanceReport
import com.lucasrech.thebill.domain.report.BalanceReports
import com.lucasrech.thebill.domain.usecase.Invoices
import com.lucasrech.thebill.report.ReportEmail
import com.lucasrech.thebill.report.ReportPdf
import com.lucasrech.thebill.ui.common.AmountSummary
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.Field
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.MonthSelector
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth

private const val PREFS = "relatorio"
private const val KEY_EMAIL = "email"

private fun load(app: AppGraph, from: YearMonth, to: YearMonth, today: LocalDate): BalanceReport {
    val purchases = app.purchases.purchases()
    val payments = app.invoices.payments()
    return BalanceReports.build(
        from, to, today,
        cards = app.cards.cards(),
        purchases = purchases,
        invoices = Invoices.build(purchases, payments),
        invoicePayments = payments,
        sales = app.sales.sales(),
        expensePayments = app.expenses.payments(),
        stock = app.stock.levels(),
    )
}

/** Cria o PDF e abre o e-mail. Retorna a mensagem de erro, ou nulo se deu certo. */
private fun sendReport(context: Context, report: BalanceReport, email: String): String? {
    val from = report.months.first().month
    val to = report.months.last().month
    val period = BalanceReports.period(from, to)
    return try {
        val file = ReportEmail.file(context, "balanco-$from-a-$to.pdf")
        ReportPdf.write(file, "The Bill · Balanço", BalanceReports.lines(report))
        val sent = ReportEmail.send(
            context, file, email,
            subject = "Balanço: $period",
            body = "Segue em anexo o relatório de balanço de $period.",
        )
        if (sent) null else "Nenhum app de e-mail encontrado no celular."
    } catch (_: IOException) {
        "Não foi possível criar o arquivo. Verifique o espaço livre no celular."
    }
}

@Composable
fun ReportRoute(screen: Screen.Report, app: AppGraph, nav: Navigator) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val today = LocalDate.now()
    var email by rememberSaveable { mutableStateOf(prefs.getString(KEY_EMAIL, "").orEmpty()) }
    var fromText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    var toText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val from = YearMonth.parse(fromText)
    val to = YearMonth.parse(toText)

    val problem = when {
        from > to -> "O mês inicial é depois do final."
        from.plusMonths(BalanceReports.MAX_MONTHS - 1L) < to ->
            "Escolha no máximo ${BalanceReports.MAX_MONTHS} meses."
        else -> null
    }
    val report = remember(screen, nav.dataVersion, fromText, toText) {
        if (problem == null) load(app, from, to, today) else null
    }

    FormColumn("Relatório por e-mail", onBack = { nav.back() }) {
        Field(
            "Seu e-mail",
            email,
            { email = it; error = null },
            keyboard = KeyboardType.Email,
            help = "Fica salvo neste celular para os próximos envios.",
            imeAction = ImeAction.Done,
        )
        Text("De")
        MonthSelector(from) { fromText = it.toString() }
        Text("Até")
        MonthSelector(to) { toText = it.toString() }

        problem?.let { ErrorText(it) }
        report?.let {
            AmountSummary("Vendas no período", it.salesCents)
            AmountSummary("Saldo do período", it.cashResultCents)
        }
        error?.let { ErrorText(it) }
        BigButton("Gerar e enviar") {
            val current = report ?: return@BigButton
            if (!BalanceReports.isEmail(email)) {
                error = "Informe um e-mail válido."
            } else {
                prefs.edit().putString(KEY_EMAIL, email.trim()).apply()
                error = sendReport(context, current, email.trim())
            }
        }
        Text("Seu app de e-mail abrirá com o PDF anexado. Confira e toque em enviar.")
    }
}
