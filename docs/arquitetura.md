# Arquitetura até a versão final

Princípios: nenhuma dependência nova; regras em `domain/` (Kotlin puro); dinheiro em `Long` (centavos); dados já instalados nunca são apagados.

## 1. Regras de negócio adotadas (padrões a confirmar com o dono)

| # | Tema | Padrão implementado |
|---|---|---|
| R1 | Custo do produto | Custo unitário da compra mais recente; sem compra, o custo digitado. O rateio de juros/desconto da compra é ignorado. |
| R2 | Venda sem estoque | Avisa e deixa vender (estoque pode ficar negativo). |
| R3 | Dinheiro e Pix | Recebidos no dia da venda. |
| R4 | Débito | Recebido no dia da venda, sem taxa. |
| R5 | Crédito | Parcela `i` entra em data + `i` meses, sem taxa de maquininha; considerada recebida sozinha. |
| R6 | Fiado | Vencimentos escolhidos na venda; só conta como recebido quando marcado. Atrasado aparece em destaque e **não** entra na previsão. |
| R7 | Fatura paga | Marca a fatura inteira (cartão + mês). Se entrar compra depois, mostra a diferença em aberto. |
| R8 | Saldo inicial | O usuário informa o valor em caixa e a data; movimentos anteriores à data não somam. |
| R9 | Alerta de fatura | 3 dias antes do vencimento (configurável). |

## 2. Camadas e pacotes (`com.lucasrech.thebill`)

```
domain/model        entidades (sem Android)
domain/repository   interfaces
domain/usecase      cálculos puros: recebem listas, devolvem resultados
domain/backup       validação do arquivo de backup
data/local          Database, Schema (SQL), migração
data/repository     implementações SQLite
ui/nav              Screen, Navigator, AppGraph
ui/theme, ui/common design system
ui/<área>           home, cards, purchases, invoices, stock, sales, cashflow, settings
backup/, notifications/   integração com Android
```

Dependências: `ui -> domain <- data`. A UI só conhece interfaces (via `AppGraph`). Sem ViewModel, Room ou lib de navegação. Consultas síncronas (volume pequeno).

## 3. Banco: v1 -> v2

`onCreate` cria o esquema v1 (igual ao atual) e chama `migrate(1, 2)`: instalação nova e atualização seguem o mesmo caminho. `onUpgrade` roda em transação (falhou, nada muda). Nada de `DROP`, `DELETE` ou recriação de tabela.

```sql
CREATE TABLE products(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  name_key TEXT NOT NULL UNIQUE,              -- nome normalizado
  cost_cents INTEGER NOT NULL DEFAULT 0,
  price_cents INTEGER NOT NULL DEFAULT 0,     -- 0 = sem preço
  min_stock INTEGER NOT NULL DEFAULT 0);
ALTER TABLE items ADD COLUMN product_id INTEGER REFERENCES products(id);
CREATE INDEX idx_items_product ON items(product_id);
CREATE TABLE stock_adjustments(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  product_id INTEGER NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  date INTEGER NOT NULL, delta INTEGER NOT NULL, reason TEXT NOT NULL DEFAULT '');
CREATE TABLE sales(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  date INTEGER NOT NULL, method TEXT NOT NULL,
  customer TEXT NOT NULL DEFAULT '', total_cents INTEGER NOT NULL);
CREATE TABLE sale_items(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  sale_id INTEGER NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
  product_id INTEGER NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
  name TEXT NOT NULL, quantity INTEGER NOT NULL,
  unit_price_cents INTEGER NOT NULL, unit_cost_cents INTEGER NOT NULL);
CREATE TABLE receivables(
  sale_id INTEGER NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
  number INTEGER NOT NULL, due_date INTEGER NOT NULL,
  amount_cents INTEGER NOT NULL, received_date INTEGER,   -- NULL = a receber
  PRIMARY KEY(sale_id, number));
CREATE TABLE invoice_payments(
  card_id INTEGER NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
  invoice TEXT NOT NULL, paid_date INTEGER NOT NULL, amount_cents INTEGER NOT NULL,
  PRIMARY KEY(card_id, invoice));
CREATE TABLE expenses(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  description TEXT NOT NULL, amount_cents INTEGER NOT NULL,
  first_date INTEGER NOT NULL, monthly INTEGER NOT NULL DEFAULT 0,
  end_month TEXT);                                        -- NULL = sem fim
CREATE TABLE expense_payments(
  expense_id INTEGER NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
  month TEXT NOT NULL, paid_date INTEGER NOT NULL, amount_cents INTEGER NOT NULL,
  PRIMARY KEY(expense_id, month));
CREATE TABLE settings(key TEXT PRIMARY KEY, value INTEGER NOT NULL);
-- opening_balance_cents=0, opening_balance_date=<dia da migração>, alert_days=3
```

Datas em `epochDay`; meses em texto `AAAA-MM`.

### Ligar itens já salvos a produtos (Kotlin, na mesma transação)
1. Ler `items` com a data da compra.
2. Agrupar por `ProductName.key(name)`: trim, espaços repetidos viram um, minúsculas, sem acentos (`java.text.Normalizer`). Não usar `lower()` do SQLite (só ASCII).
3. Criar um produto por grupo, com a grafia e o custo da compra mais recente.
4. `UPDATE items SET product_id = ?`. `items.name` permanece como histórico.

Nomes diferentes para a mesma coisa ("Coca 2L" e "Coca-Cola 2L") viram produtos separados; a tela de estoque oferece **Juntar produtos**. Como já pode ter havido vendas fora do app, a tela oferece **Contar estoque** (grava um ajuste).

**Estoque não é coluna**, é calculado: `SUM(items.quantity) - SUM(sale_items.quantity) + SUM(stock_adjustments.delta)`. Editar ou excluir compra/venda corrige o estoque sozinho.

### Cópia de segurança antes de migrar
A versão instalada não tem backup. Antes de abrir o helper pela primeira vez, se `user_version` (bytes 60-63 do cabeçalho) for 1, copiar `thebill.db` e os arquivos `-wal`/`-journal`, se existirem, para `filesDir/antes-da-v2/`. Se a cópia falhar, não migrar.

### Edição de compra
Em transação: atualizar `purchases`, substituir `items` e `installments`. Parcelas só são recalculadas se cartão, data, total ou quantidade de parcelas mudarem (preserva vencimentos antigos quando os dias do cartão mudaram). O ajuste manual de fatura é a diferença em meses entre `installments[0].invoice` e `firstInvoice(card, date)`.

## 4. Contratos

Modelos novos em `domain/model` (os atuais permanecem; `PurchaseItem` ganha `productId: Long? = null` como **último** parâmetro):

```kotlin
data class Product(val id: Long = 0, val name: String, val costCents: Long, val priceCents: Long, val minStock: Int)
data class StockLevel(val product: Product, val quantity: Int) // low = minStock > 0 && quantity <= minStock
enum class PaymentMethod { CASH, PIX, DEBIT, CREDIT, STORE_CREDIT }
data class SaleItem(val productId: Long, val name: String, val quantity: Int, val unitPriceCents: Long, val unitCostCents: Long)
data class Receivable(val saleId: Long, val number: Int, val dueDate: LocalDate, val amountCents: Long, val receivedDate: LocalDate?)
data class Sale(val id: Long = 0, val date: LocalDate, val method: PaymentMethod, val customer: String,
                val totalCents: Long, val items: List<SaleItem>, val receivables: List<Receivable>)
data class InvoicePayment(val cardId: Long, val invoice: YearMonth, val paidDate: LocalDate, val amountCents: Long)
data class Invoice(val cardId: Long, val month: YearMonth, val dueDate: LocalDate,
                   val totalCents: Long, val paidCents: Long) // openCents = max(total - paid, 0)
data class Expense(val id: Long = 0, val description: String, val amountCents: Long,
                   val firstDate: LocalDate, val monthly: Boolean, val endMonth: YearMonth? = null)
data class ExpensePayment(val expenseId: Long, val month: YearMonth, val paidDate: LocalDate, val amountCents: Long)
data class Settings(val openingBalanceCents: Long, val openingDate: LocalDate, val alertDays: Int)
data class MonthForecast(val month: YearMonth, val inflowCents: Long, val invoicesByCard: Map<Long, Long>,
                         val expensesCents: Long, val endBalanceCents: Long)
data class Alert(val key: String, val kind: Kind, val title: String, val message: String) {
    enum class Kind { INVOICE_DUE, INVOICE_OVERDUE, NEGATIVE_MONTH }
}
```

`domain/repository/Repositories.kt`:

```kotlin
interface CardRepository {
    fun cards(): List<Card>
    fun saveCard(card: Card)
    fun deleteCard(id: Long): Boolean
}
interface PurchaseRepository {
    fun purchases(): List<Purchase>
    fun addPurchase(purchase: Purchase)     // item sem productId: acha pelo nome ou cria o produto
    fun updatePurchase(purchase: Purchase)
    fun deletePurchase(id: Long)
}
interface InvoiceRepository {
    fun payments(): List<InvoicePayment>
    fun pay(payment: InvoicePayment)        // insere ou substitui
    fun unpay(cardId: Long, invoice: YearMonth)
}
interface StockRepository {
    fun levels(): List<StockLevel>
    fun saveProduct(product: Product): Long // nome duplicado: IllegalArgumentException
    fun adjust(productId: Long, delta: Int, date: LocalDate, reason: String)
    fun merge(fromId: Long, intoId: Long)   // move itens, vendas e ajustes; apaga "from"
    fun deleteProduct(id: Long): Boolean    // false se há compras ou vendas
}
interface SaleRepository {
    fun sales(): List<Sale>
    fun addSale(sale: Sale)
    fun deleteSale(id: Long)
    fun setReceived(saleId: Long, number: Int, date: LocalDate?)
}
interface ExpenseRepository {
    fun expenses(): List<Expense>
    fun payments(): List<ExpensePayment>
    fun save(expense: Expense)
    fun delete(id: Long)
    fun pay(payment: ExpensePayment)
    fun unpay(expenseId: Long, month: YearMonth)
}
interface SettingsRepository {
    fun settings(): Settings
    fun save(settings: Settings)
}
```

Casos de uso (`domain/usecase`, todos `object`; `today` sempre por parâmetro):

```kotlin
ProductName.key(name: String): String
Invoices.build(purchases: List<Purchase>, payments: List<InvoicePayment>): List<Invoice> // ordenado por vencimento
Invoices.availableLimit(card: Card, invoices: List<Invoice>): Long
SaleSchedule.receivables(method: PaymentMethod, date: LocalDate, totalCents: Long,
                         count: Int = 1, firstDue: LocalDate = date): List<Receivable> // usa InvoiceCalculator.split
ExpenseSchedule.occurrences(expense: Expense, until: YearMonth): List<Pair<YearMonth, LocalDate>>
CashFlow.forecast(today: LocalDate, settings: Settings, invoices: List<Invoice>, payments: List<InvoicePayment>,
                  sales: List<Sale>, expenses: List<Expense>, expensePayments: List<ExpensePayment>,
                  months: Int = 12): List<MonthForecast>
CashFlow.currentBalance(today: LocalDate, settings: Settings, payments: List<InvoicePayment>,
                        sales: List<Sale>, expensePayments: List<ExpensePayment>): Long
Alerts.evaluate(today: LocalDate, alertDays: Int, cards: List<Card>, invoices: List<Invoice>,
                forecast: List<MonthForecast>): List<Alert>
```

**Fluxo de caixa:** saldo atual = saldo inicial + recebidos - faturas e despesas pagas, só com data entre `openingDate` e hoje. Cada mês soma o **pendente**; atrasados (fatura, despesa) entram no mês atual, fiado atrasado não (R6). `endBalance(m) = endBalance(m-1) + entradas - faturas - despesas`, partindo do saldo atual. O que está pago nunca conta duas vezes. Ao marcar pago, a data sugerida é o vencimento se já passou, senão hoje: assim faturas antigas da v1 não derrubam o saldo.

## 5. Navegação e UI

```kotlin
// ui/nav
sealed interface Screen {
    data object Home : Screen; data object Purchases : Screen; data object Sales : Screen
    data object Stock : Screen; data object CashFlow : Screen
    data object Cards : Screen; data class CardEdit(val id: Long = 0) : Screen
    data class PurchaseDetail(val id: Long) : Screen; data class PurchaseEdit(val id: Long = 0) : Screen
    data object Invoices : Screen; data class InvoiceDetail(val cardId: Long, val month: String) : Screen
    data class ProductEdit(val id: Long = 0) : Screen
    data class SaleDetail(val id: Long) : Screen; data object SaleNew : Screen
    data object Expenses : Screen; data class ExpenseEdit(val id: Long = 0) : Screen
    data object Settings : Screen
}
interface Navigator { fun go(screen: Screen); fun back(); fun dataChanged(); val dataVersion: Int }
class AppGraph(val cards: CardRepository, val purchases: PurchaseRepository, val invoices: InvoiceRepository,
               val stock: StockRepository, val sales: SaleRepository, val expenses: ExpenseRepository,
               val settings: SettingsRepository)
```

- Barra inferior: Início, Compras, Vendas, Estoque, Caixa. Cartões, Faturas e Ajustes são abertos pelo Início.
- Pilha de telas própria, salva com `rememberSaveable`; `BackHandler` volta; `rememberSaveableStateHolder` preserva formulários.
- Cada área expõe `@Composable fun XxxRoute(screen: Screen.Xxx, app: AppGraph, nav: Navigator)`, com o mesmo nome do `Screen` (`CardsRoute`, `CardEditRoute`, `SettingsRoute`...; início: `HomeRoute`). Recarrega com `remember(nav.dataVersion) { ... }` e chama `nav.dataChanged()` após gravar.

### Design (contemporâneo, claro, acessível)
- Material 3, temas claro e escuro, verde como cor primária; contraste mínimo 4,5:1.
- Toque mínimo de 48 dp (botões principais 56 dp); textos em `sp`, sem cortar com fonte em 200%.
- Cor nunca é o único sinal (ícone ou texto junto: "Atrasada", "Estoque baixo").
- Ícones vetoriais próprios em `res/drawable` no lugar dos emojis, com rótulo para TalkBack.
- `ui/common` mantém `FormColumn`, `Field`, `BigButton`, `ConfirmDialog`, `brazilian()` e acrescenta:

```kotlin
ScreenList(title: String, content: LazyListScope.() -> Unit)
ItemCard(title: String, subtitle: String, trailing: String? = null, onClick: (() -> Unit)? = null)
EmptyState(message: String, actionLabel: String? = null, onAction: () -> Unit = {})
StatusLabel(text: String, tone: Tone)                 // enum Tone { OK, WARNING, DANGER, NEUTRAL }
AmountSummary(label: String, cents: Long, tone: Tone = Tone.NEUTRAL)
DateField(label: String, date: LocalDate, onChange: (LocalDate) -> Unit)
ChoiceChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit)
SecondaryButton(text: String, onClick: () -> Unit)
// ConfirmDialog ganha confirmLabel: String = "Excluir"
```

## 6. Backup e restauração
- Formato: o próprio arquivo SQLite (completo e migrado automaticamente). Nome `the-bill-AAAA-MM-DD.thebill`, escolhido com `CreateDocument`/`OpenDocument` (já em `activity-compose`), sem permissão de armazenamento.
- Exportar: `database.close()` (consolida o WAL), copiar para o `Uri`, reabrir sob demanda.
- Restaurar: copiar para arquivo temporário; validar cabeçalho `SQLite format 3`, `user_version` entre 1 e a atual, `PRAGMA integrity_check`, `foreign_key_check` e tabelas esperadas; confirmar ("substitui todos os dados"); guardar o banco atual como `.bak`; fechar, substituir, apagar `-wal`/`-shm`/`-journal`, reabrir (migra se for v1). Falhou: voltar o `.bak`. Depois, `nav.dataChanged()` e reagendar alertas.
- A tela Ajustes mostra a data do último backup.

## 7. Alertas e notificações
- No app: cartões de alerta no Início, vindos de `Alerts.evaluate` (estoque baixo aparece à parte).
- Fora do app: `AlarmManager.setAndAllowWhileIdle` para as próximas 9h (horário aproximado, sem permissão de alarme exato); o `BroadcastReceiver` avalia, notifica e agenda o dia seguinte. Reagendar ao abrir o app, em `BOOT_COMPLETED` e `MY_PACKAGE_REPLACED`.
- Permissões: `POST_NOTIFICATIONS` (pedir no Android 13+ ao ativar em Ajustes) e `RECEIVE_BOOT_COMPLETED`. Canal `alertas`; `Notification.Builder` do framework; ícone monocromático.
- Não repetir: `Alert.key` já notificado fica em `SharedPreferences`.

## 8. Testes
- JUnit em `app/src/test/.../domain/`: parcelas e datas (existentes), `ProductName.key`, `Invoices` (parcial, limite), `SaleSchedule` (fim de mês, centavos), `ExpenseSchedule` (dia 31, ano bissexto, fim), `CashFlow` (virada de ano, atrasados, sem contagem dupla, data do saldo inicial), `Alerts` (limites de N dias), cabeçalho de backup.
- `data/` não roda em JVM (SQLite do Android). Testar o SQL da migração com `python3 -I` + `sqlite3` sobre um banco v1 de exemplo, em diretório temporário.
- Teste local de `domain/` (o CI usa versões mais novas e é quem vale):

```bash
L=/opt/gradle/lib; O=$(mktemp -d); M=app/src/main/java/com/lucasrech/thebill/domain
CP=$(ls $L/kotlin-*.jar $L/kotlinx-coroutines*.jar $L/trove4j*.jar $L/annotations*.jar | tr '\n' ':')
T=$L/kotlin-stdlib-2.0.21.jar:$L/junit-4.13.2.jar:$L/hamcrest-core-1.3.jar
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -cp "$T" -d $O $M app/src/test/java/com/lucasrech/thebill/domain
java -cp "$O:$T" org.junit.runner.JUnitCore com.lucasrech.thebill.domain.MoneyTest   # listar as classes de teste
```

- No celular (antes/depois): atualizar **por cima** do app instalado, sem desinstalar; conferir cartões, compras e parcelas; produtos criados; backup, restauração e notificação.

## 9. Tarefas e donos de arquivos

Caminhos relativos a `app/src/main/java/com/lucasrech/thebill/`, salvo indicação.

| Tarefa | Dono exclusivo de | Depende |
|---|---|---|
| T0 Contratos | `domain/model/**`, `domain/repository/**`, `ui/nav/**` | - |
| T1 Regras | `domain/usecase/**`, testes de usecase e model | T0 |
| T2 Dados | `data/**` (migração, cópia pré-v2, repositórios; remove `Repository.kt` só na T8) | T0, `ProductName` da T1 |
| T3 Design | `ui/theme/**`, `ui/common/**`, `app/src/main/res/**` (exceto `drawable/ic_notification.xml`) | - |
| T4 Cartões, compras, faturas | `ui/cards/**`, `ui/purchases/**`, `ui/invoices/**` (novas Routes; `CardPicker` fica aqui) | T0, T3 |
| T5 Estoque e vendas | `ui/stock/**`, `ui/sales/**` | T0, T3 |
| T6 Caixa e despesas | `ui/cashflow/**` (inclui saldo inicial) | T0, T3 |
| T7 Backup e alertas | `backup/**`, `notifications/**`, `domain/backup/**` e seus testes, `ui/settings/**`, `AndroidManifest.xml`, `drawable/ic_notification.xml` | T0, T3; agenda usa T1 |
| T8 Integração (por último) | `MainActivity.kt`, `ui/home/**`, Gradle, `.github/**`, `README.md`, `CLAUDE.md`, `docs/requisitos.md`; apagar `data/repository/Repository.kt` | todas |

Notas:
- T0 e a assinatura dos componentes de T3 vêm antes; depois T1-T7 em paralelo. Mudança de contrato volta para o dono da T0.
- Durante a transição, `HomeScreen` e `Repository.kt` antigos continuam existindo; T4 pode quebrar o `HomeScreen` até a T8, então só integrar na `main` com tudo pronto e o CI verde (push na `main` publica APK).
- Contratos para T7: `BackupManager` recebe `Context` e o `Database`; `SettingsRoute` recebe isso por `(screen, app, nav, backup: BackupManager)`; T2 expõe `class Database(context)` com `close()` e `VERSION` público.
- Entrega: o ideal é um APK de dados+design (migração) testado no celular antes das telas novas, conforme a regra "uma etapa por vez".
