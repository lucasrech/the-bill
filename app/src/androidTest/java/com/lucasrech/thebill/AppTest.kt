package com.lucasrech.thebill

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.data.local.Schema
import com.lucasrech.thebill.data.repository.SqliteCardRepository
import com.lucasrech.thebill.data.repository.SqliteInvoiceRepository
import com.lucasrech.thebill.data.repository.SqlitePurchaseRepository
import com.lucasrech.thebill.data.repository.SqliteSettingsRepository
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.OTHER_PAYMENT_ID
import com.lucasrech.thebill.domain.model.Purchase
import com.lucasrech.thebill.domain.model.PurchaseItem
import com.lucasrech.thebill.domain.model.Settings
import com.lucasrech.thebill.domain.report.ReportLine
import com.lucasrech.thebill.domain.usecase.InvoiceCalculator
import com.lucasrech.thebill.report.ReportPdf
import java.io.File
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith

/** Toca nas telas num Android emulado, confere o banco e guarda capturas. */
@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule val ui = createEmptyComposeRule()
    @get:Rule val testName = TestName()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val today = LocalDate.now()
    private var screen: ActivityScenario<MainActivity>? = null

    private val database get() = Database.get(context)
    private val purchases get() = SqlitePurchaseRepository(database)
    private val invoices get() = SqliteInvoiceRepository(database)
    private val settings get() = SqliteSettingsRepository(database)

    @Before
    fun emptyDatabase() {
        database.close()
        context.deleteDatabase(Database.NAME)
        context.getSharedPreferences("alertas", 0).edit().clear().commit()
    }

    @After
    fun close() {
        shot("fim-${testName.methodName}")
        screen?.close()
    }

    private fun open() {
        screen = ActivityScenario.launch(MainActivity::class.java)
        ui.waitForIdle()
    }

    private fun shot(name: String) {
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        ui.waitForIdle()
        Thread.sleep(400)
        val image = instrumentation.uiAutomation.takeScreenshot() ?: return
        File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tap(text: String) {
        ui.waitForIdle()
        var matcher = hasText(text) and hasClickAction()
        if (ui.onAllNodes(matcher).fetchSemanticsNodes().isEmpty()) {
            // Itens de lista podem ter só a descrição falada no lugar do texto.
            val spoken = hasContentDescription(text, substring = true) and hasClickAction()
            if (ui.onAllNodes(spoken).fetchSemanticsNodes().isEmpty()) {
                ui.onNode(hasScrollToNodeAction()).performScrollToNode(matcher)
            } else {
                matcher = spoken
            }
        }
        val node = ui.onNode(matcher)
        try {
            node.performScrollTo()
        } catch (_: AssertionError) {
            // Botão fixo ou item de lista: não precisa rolar.
        }
        node.performClick()
        ui.waitForIdle()
    }

    private fun card() {
        SqliteCardRepository(database).saveCard(Card(0, "Azul", 5, 15, 500_000))
    }

    private fun buy(supplier: String, cents: Long) {
        val card = SqliteCardRepository(database).cards().single()
        purchases.addPurchase(
            Purchase(
                cardId = card.id,
                date = today,
                supplier = supplier,
                totalCents = cents,
                items = listOf(PurchaseItem("Arroz $supplier", 1_000, cents)),
                installments = InvoiceCalculator.installments(card, cents, 1, InvoiceCalculator.firstInvoice(card, today)),
            ),
        )
    }

    @Test
    fun atualizarDoBancoAntigoMantemOsPagamentos() {
        context.openOrCreateDatabase(Database.NAME, 0, null).use { db ->
            (Schema.V1 + Schema.MIGRATE_1_2).forEach(db::execSQL)
            db.execSQL(Schema.INSERT_OPENING_DATE, arrayOf<Any>(today.toEpochDay()))
            db.execSQL("INSERT INTO cards VALUES(1, 'Azul', 5, 15, 500000)")
            db.execSQL("INSERT INTO invoice_payments VALUES(1, '2026-11', 20000, 70000)")
            db.version = 2
        }
        assertEquals(listOf(70_000L), invoices.payments().map { it.amountCents })
        open()
    }

    @Test
    fun pagarDeNovoGuardaDoisPagamentos() {
        card()
        buy("Atacado", 100_000)
        open()
        tap("Ver fatura de Azul")
        tap("Marcar como paga")
        screen?.close()
        buy("Mercado", 5_000)
        open()
        tap("Ver fatura de Azul")
        shot("fatura-com-diferenca")
        tap("Marcar como paga")
        assertEquals(listOf(100_000L, 5_000L), invoices.payments().map { it.amountCents })
    }

    private fun deletePaidPurchase(choice: String) {
        card()
        buy("Atacado", 100_000)
        open()
        tap("Ver fatura de Azul")
        tap("Marcar como paga")
        screen?.close()
        open()
        tap("Compras")
        tap("Atacado")
        tap("Excluir compra")
        shot("excluir-compra-paga")
        tap(choice)
        assertEquals(0, purchases.purchases().size)
    }

    @Test
    fun excluirCompraPagaDesfazendoOPagamento() {
        deletePaidPurchase("Desfazer o pagamento")
        assertEquals(0, invoices.payments().size)
    }

    @Test
    fun excluirCompraPagaMantendoOPagamento() {
        deletePaidPurchase("Manter o pagamento")
        assertEquals(1, invoices.payments().size)
    }

    @Test
    fun salvarSaldoVazioNaoMudaNada() {
        val before = Settings(100_000, today.minusDays(10), 3)
        settings.save(before)
        open()
        tap("Mais")
        tap("Caixa")
        tap("Informar saldo")
        shot("informar-saldo")
        tap("Salvar saldo")
        ui.onNodeWithText("Digite um valor, como 25,90.").assertExists()
        assertEquals(before, settings.settings())
    }

    @Test
    fun compraEmOutrosSemCartaoENaoVendeFiado() {
        open()
        tap("Compras")
        tap("Nova compra")
        ui.onNode(hasText("Fornecedor")).performScrollTo().performTextInput("Feira")
        ui.onNode(hasText("Produto 1")).performScrollTo().performTextInput("Banana")
        ui.onNode(hasText("Custo por un")).performScrollTo().performTextInput("25,00")
        tap("Salvar compra · ${Money.format(2_500)}")
        assertEquals(listOf(OTHER_PAYMENT_ID), purchases.purchases().map { it.cardId })
        assertEquals(0, SqliteCardRepository(database).cards().size)
        tap("Vendas")
        tap("Nova venda")
        ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Pix"))
        ui.onAllNodes(hasText("Fiado")).assertCountEquals(0)
    }

    @Test
    fun passeioPelasTelas() {
        open()
        shot("01-inicio-vazio")
        card()
        buy("Atacado", 120_000)
        screen?.close()
        open()
        shot("02-inicio")
        listOf("Calendário", "Vendas", "Compras", "Mais").forEachIndexed { index, tab ->
            tap(tab)
            shot("0${index + 3}-$tab")
        }
        listOf("Produtos", "Caixa", "Relatório de balanço", "Cartões", "Ajustes e backup")
            .forEachIndexed { index, entry ->
                tap("Mais")
                tap(entry)
                shot("1$index-$entry")
                screen?.close()
                open()
            }
        tap("Compras")
        tap("Nova compra")
        shot("20-nova-compra")
    }

    @Test
    fun excluirCartaoApagaAsCompras() {
        card()
        buy("Atacado", 30_000)
        open()

        tap("Mais")
        tap("Cartões")
        tap("Azul")
        tap("Excluir cartão")
        shot("30-excluir-cartao")
        tap("Excluir")

        assertEquals(0, SqliteCardRepository(database).cards().size)
        assertEquals(0, purchases.purchases().size)
    }

    @Test
    fun apagarTodosOsDados() {
        card()
        buy("Atacado", 30_000)
        open()

        tap("Mais")
        tap("Ajustes e backup")
        tap("Apagar todos os dados")
        shot("31-apagar-tudo")
        tap("Apagar tudo")

        assertEquals(0, SqliteCardRepository(database).cards().size)
        assertEquals(0, purchases.purchases().size)
    }

    @Test
    fun relatorioViraPdf() {
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val file = File(context.cacheDir, "teste.pdf")
        val lines = listOf(ReportLine("Resumo", heading = true)) + List(80) { ReportLine("Linha $it", "R$ 1,00") }
        ReportPdf.write(file, "Balcão · Balanço", lines, context)
        PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
            assertEquals(2, pdf.pageCount)
            pdf.openPage(0).use { page ->
                val image = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                image.eraseColor(Color.WHITE)
                page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                if (folder != null) {
                    File(folder, "relatorio.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }
}
