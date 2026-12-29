# Design do Balcão

Para o dono de um pequeno comércio, no Galaxy S24+, com pouca paciência. Metas:

1. Abrir o app e saber **quanto vai pagar e se o dinheiro dá**.
2. Registrar uma venda de um item em **até 4 toques**.
3. Uma ação principal por tela, palavras do dia a dia, nada escondido em gestos.

Só Compose UI + Material 3. Itens marcados com **(P)** dependem de decisão de negócio (seção 9).

## 1. Navegação

Barra inferior com 5 destinos, sempre com ícone **e** texto:

| Destino | Para quê | Telas internas |
|---|---|---|
| **Início** | Resumo e alertas | Ajustes (engrenagem no topo) |
| **Vendas** | Vender e ver vendas | Nova venda, Fiado, detalhe |
| **Compras** | Compras parceladas | Nova compra, detalhe |
| **Produtos** | Estoque e preços | Produto, ajuste de quantidade |
| **Caixa** | O futuro do dinheiro | Abas: **12 meses**, **Faturas**, **Despesas** |

- **Cartões** abre por Caixa > Faturas ("Meus cartões"), por Ajustes e pelos estados vazios de Compras.
- Telas internas: barra superior com seta "Voltar" e título; sem barra inferior.
- Voltar do sistema: tela interna volta à lista; destino volta ao Início; Início sai.
- Sair de formulário alterado pergunta "Descartar o que foi digitado?".
- Cada destino mantém sua rolagem. Navegação feita com estado próprio (sem biblioteca nova).
- Antes de cada etapa ficar pronta, o destino dela **não aparece** na barra (nada de "em breve").

## 2. Telas

Padrão: `Scaffold` + barra superior + `LazyColumn` (margem 16dp) + ação principal fixa embaixo. Em listas é `ExtendedFloatingActionButton`; em formulários é botão de largura total na barra inferior, acima do teclado. O fim da lista tem 96dp livres para o botão não cobrir nada.

### 2.1 Início
```
Balcão
Meus cartões                              [Ajustes]
[! Fatura Nubank vence em 3 dias · R$ 1.250,00   >]
[! Março fica negativo: faltam R$ 430,00         >]
+ A pagar em janeiro --------------------------------+
|  R$ 3.480,00   (número grande)                     |
|  Nubank R$ 1.250,00 · vence 10/01                  |
|  Inter  R$ 2.230,00 · vence 15/01                  |
|  Ver todas as faturas                              |
+----------------------------------------------------+
[Saldo previsto no fim do mês: R$ 900,00 · Positivo]
[Estoque baixo: 4 produtos                         >]
                 [ + Nova venda ]
```
- Ordem fixa: alertas, a pagar, saldo, estoque. Sem alertas, a área some.
- "A pagar em [mês]" é o próximo mês com fatura em aberto.
- Enquanto vendas e caixa não existirem, mostra só faturas e botão "Nova compra".

### 2.2 Caixa > Faturas
- Seletor de mês no topo: botões `<` "Janeiro de 2027" `>` (sem depender de deslizar).
- Total do mês em destaque.
- Um cartão por cartão de crédito: apelido, valor, "Vence 10/01", situação (Aberta, Fechada, Vence em 3 dias, Vencida, Paga).
- Toque abre a fatura: parcelas com fornecedor, "parcela 2 de 6", data da compra e valor. Toque na parcela abre a compra.
- **(P)** Botão "Marcar como paga", com "Desfazer".
- No fim: "Meus cartões".

### 2.3 Compras
**Lista:** agrupada por mês; linha com fornecedor, data · cartão, valor à direita e "3x". Botão "Nova compra".

**Nova compra**, em uma tela rolável com 3 blocos numerados:
1. **Onde e quando:** cartão (opções de seleção, uma por linha, com "fecha dia 3 · vence dia 10"; o último usado vem marcado), data ("Hoje, 24/12/2026"), fornecedor.
2. **Produtos:** um bloco por item: nome (sugere produtos já cadastrados), quantidade com `−` e `+` e campo digitável, custo unitário, subtotal. "Adicionar produto". Remover produto pede "Desfazer" em vez de confirmação.
3. **Pagamento:** total (soma, editável em "O valor no cartão foi diferente?"), parcelas com `−` `+` e campo, resumo: "3x de R$ 100,00 · 1ª vence 10/02/2027", fatura com `<` e `>`.

Botão fixo: "Salvar compra · R$ 300,00". Ao salvar, avisa "Compra salva. Estoque atualizado." (estoque só a partir da etapa 3).

**Detalhe:** total grande, cartão e data, itens, parcelas em lista (número, mês, vencimento, valor). "Excluir compra" no fim, em texto na cor de erro.

### 2.4 Cartões
**Lista:** apelido, "Fecha dia 3 · Vence dia 10", limite. **(P)** "Disponível R$ X de R$ Y" com barra e texto.
**Formulário:** Apelido (ajuda: "Ex.: Nubank da loja. Nunca digite o número do cartão."), Dia do fechamento, Dia do vencimento, Limite. Ajuda nos dias: "Está na sua fatura." Erros aparecem no próprio campo. Excluir cartão apaga junto as compras, parcelas e pagamentos dele, depois de confirmar. Em Ajustes, "Apagar todos os dados" zera o app (os backups salvos pelo usuário continuam).

### 2.5 Produtos
**Lista:** busca no topo; filtros "Todos" e "Estoque baixo". Linha: nome, "12 unidades", preço de venda à direita; selo com ícone e texto "Estoque baixo" ou "Sem estoque". Botão "Novo produto".
**Produto:** nome, quantidade, custo, preço de venda, "Avisar quando chegar a __ unidades" **(P)**. Mostra "Lucro por unidade: R$ 4,00". Se o preço for menor que o custo, aviso (não bloqueia).
**Ajustar quantidade:** diálogo com `−` `+` e motivo (contagem, perda, outro).
Produto sem preço (vindo de compra) mostra "Definir preço".

### 2.6 Vendas (registro rápido)
**Lista:** resumo "Hoje: R$ 420,00 · 9 vendas", vendas por dia com forma de pagamento (ícone + texto), filtro "Fiado a receber". Botão "Nova venda".

**Nova venda**
```
< Nova venda
[ Buscar produto                    ]
 Refrigerante 2L   R$ 9,00        [+]     <- mais vendidos primeiro
 Arroz 5kg         R$ 28,00  [−] 2 [+]
---------------------------------------
 Como pagou?
 [Dinheiro] [Pix]
 [Débito]   [Crédito]   [Fiado]
[     Concluir venda · R$ 65,00       ]
```
- Fluxo: Nova venda, `+` no produto, forma de pagamento, Concluir.
- Formas de pagamento em botões grandes de 2 colunas (1 coluna com fonte grande), selecionado com marca de visto e borda. Nenhum vem marcado.
- Dinheiro: campo opcional "Valor recebido" e "Troco".
- Fiado: nome do cliente, "À vista" ou "Parcelado", nº de parcelas, 1º vencimento.
- Crédito: **(P)** parcelas, taxa e prazo da maquininha.
- **(P)** "Venda avulsa" (só valor, sem produto).
- Estoque insuficiente: "Só há 1 em estoque. Vender mesmo assim?" **(P)**
- Ao concluir: volta à lista com "Venda de R$ 65,00 registrada" e ação "Desfazer".

**Fiado:** por cliente: total devido, próximas parcelas, "Vencido desde 05/12". "Receber" registra a entrada.

### 2.7 Caixa > 12 meses
```
[Aviso: 2 meses ficam negativos]
Janeiro 2027                    R$ 900,00
[visto] Positivo   ████████░░░
Fevereiro 2027                - R$ 430,00
[!] Negativo       ███░░░░░░░░
```
- 12 linhas com mês, saldo previsto acumulado, situação em ícone + texto e sinal de menos. A barra é só reforço (decorativa para o TalkBack).
- Toque expande: Saldo anterior, + Entradas, − Faturas (por cartão), − Outras despesas, = Saldo.
- **(P)** "Saldo que você tem hoje" editável no topo.
- Nota fixa: "Previsão com o que já foi registrado."

### 2.8 Caixa > Despesas
**Lista** por mês: descrição, vencimento, valor, "Repete todo mês", "Paga". Botão "Nova despesa".
**Formulário:** descrição (atalhos: Aluguel, Luz, Água, Internet, Salário), valor, data, "Repetir todo mês" com data final opcional. Ao editar repetida: "Só esta" ou "Esta e as próximas".

### 2.9 Ajustes e backup
- **Backup:** "Último backup: 20/12/2026" ou "Você nunca fez backup". Botão "Salvar backup" (seletor de arquivos do Android, nome `thebill-2026-12-24.json`; orientar a guardar fora do celular, ex.: Drive).
- **Restaurar:** escolher arquivo, mostrar o que há nele e confirmar: "Os dados atuais serão substituídos."
- **Alertas:** ligar avisos (pede permissão de notificação só aqui, explicando antes), "Avisar __ dias antes do vencimento" **(P)**.
- Meus cartões. Versão do app.
- Início lembra de fazer backup após 30 dias sem um.

## 3. Sistema visual

### 3.0 Marca: Balcão

- **Frase:** "Veja a conta antes de ela chegar."
- **Símbolo:** a letra "ã" pousada sobre um balcão (ícone, ícone temático e notificação).
- **Logotipo:** "balcão" desenhado em formas geométricas, com o til na cor da madeira (`BrandLogo`).
- **Cores "Porto Sereno":** azul-petróleo (marca e ação), madeira (só identidade, nunca indica situação) e papel (fundo).
- **Letra:** Atkinson Hyperlegible Next (SIL OFL 1.1, licença em `assets/licencas`).
- **Voz:** primeiro o fato, depois o que fazer. Não prometer segurança nem nuvem.

Tema claro/escuro segue o sistema. **Sem cor dinâmica** (preserva o contraste verificado).

### 3.1 Paleta

| Papel | Claro | Escuro |
|---|---|---|
| primary | `#165E72` | `#96CEE1` |
| onPrimary | `#FFFFFF` | `#022E3A` |
| primaryContainer | `#C5E8F4` | `#1A4957` |
| onPrimaryContainer | `#022B37` | `#CBEBF5` |
| tertiary (madeira) | `#714C29` | `#E1BC9C` |
| secondaryContainer | `#D6E4E7` | `#354649` |
| onSecondaryContainer | `#1A292D` | `#DAE7E9` |
| background / surface | `#FAF7F1` | `#15120E` |
| onSurface | `#1F1D17` | `#E5E3DC` |
| surfaceContainerLow (cartões) | `#FEFBF5` | `#1C1A15` |
| surfaceContainer (barra) | `#F3F0EA` | `#22201B` |
| surfaceContainerHigh (diálogos) | `#ECEAE4` | `#2C2A25` |
| onSurfaceVariant | `#4B473F` | `#C8C4B9` |
| outline | `#78746B` | `#969288` |
| outlineVariant (só decorativo) | `#CBC7BC` | `#4B473F` |
| error | `#BA3537` | `#ED7569` |
| onError | `#FFFFFF` | `#3F0002` |
| errorContainer | `#FED9D2` | `#781111` |
| onErrorContainer | `#530104` | `#FEE0DA` |
| success (extra) | `#27713C` | `#7FD2A9` |
| successContainer (extra) | `#CCEDD2` | `#0F4C27` |
| onSuccessContainer (extra) | `#013315` | `#D6F0DA` |
| warning (extra) | `#724303` | `#FFDA72` |
| warningContainer (extra) | `#F8DEBE` | `#593801` |
| onWarningContainer (extra) | `#3A2300` | `#F8E4CB` |

### 3.2 Contraste (WCAG 2.x)

Razão = (L1 + 0,05) / (L2 + 0,05), com L = luminância relativa sRGB. Mínimo AA: 4,5 para texto; 3 para bordas e ícones de controle. Todos os pares abaixo passam.

| Frente / fundo | Claro | Escuro | Mínimo |
|---|---|---|---|
| onPrimary / primary | 7.30 | 8.40 | 4.5 |
| onPrimaryContainer / primaryContainer | 11.56 | 7.84 | 4.5 |
| onSecondaryContainer / secondaryContainer | 11.52 | 7.81 | 4.5 |
| onSurface / background | 15.76 | 14.54 | 4.5 |
| onSurface / surfaceContainerLow | 16.31 | 13.54 | 4.5 |
| onSurface / surfaceContainer | 14.81 | 12.67 | 4.5 |
| onSurface / surfaceContainerHigh | 14.01 | 11.16 | 4.5 |
| onSurfaceVariant / background | 8.64 | 10.72 | 4.5 |
| onSurfaceVariant / surfaceContainerLow | 8.95 | 9.98 | 4.5 |
| onSurfaceVariant / surfaceContainer | 8.13 | 9.34 | 4.5 |
| onSurfaceVariant / surfaceContainerHigh | 7.68 | 8.23 | 4.5 |
| primary / background | 6.82 | 10.86 | 4.5 |
| primary / surfaceContainerLow | 7.06 | 10.11 | 4.5 |
| primary / surfaceContainerHigh | 6.06 | 8.34 | 4.5 |
| error / background | 5.38 | 6.53 | 4.5 |
| error / surfaceContainerLow | 5.57 | 6.08 | 4.5 |
| onError / error | 5.75 | 6.06 | 4.5 |
| onErrorContainer / errorContainer | 11.70 | 8.95 | 4.5 |
| success / background | 5.59 | 10.40 | 4.5 |
| success / surfaceContainerLow | 5.79 | 9.68 | 4.5 |
| onSuccessContainer / successContainer | 11.18 | 8.32 | 4.5 |
| warning / background | 7.79 | 13.80 | 4.5 |
| warning / surfaceContainerLow | 8.07 | 12.85 | 4.5 |
| onWarningContainer / warningContainer | 11.39 | 8.51 | 4.5 |
| outline / background | 4.36 | 6.01 | 3 |
| outline / surfaceContainerLow | 4.51 | 5.60 | 3 |
| outline / surfaceContainerHigh | 3.87 | 4.62 | 3 |

Regras: `outlineVariant` só em divisórias decorativas. Não usar transparência em texto. Pares fora da tabela precisam ser calculados antes.

No código: `ui/theme/Color.kt` (todos os papéis); `success` e `warning` em um `CompositionLocal` próprio. O tema XML da janela tem versão escura para não piscar branco ao abrir.

### 3.3 Tipografia
Atkinson Hyperlegible Next, em `sp`.

| Uso | Estilo M3 | Tamanho / linha | Peso |
|---|---|---|---|
| Valor principal | `displaySmall` | 36 / 44 | 700 |
| Título de tela | `titleLarge` | 22 / 28 | 600 |
| Título de cartão, botão | `titleMedium` | 18 / 24 | 600 |
| Texto e campos | `bodyLarge` | 16 / 24 | 400 |
| Apoio | `bodyMedium` | 14 / 20 | 400 |
| Barra inferior | `labelMedium` | 12 / 16 | 600 |

Nada abaixo de 14sp, exceto a barra inferior. Valores com números tabulares (`fontFeatureSettings = "tnum"`), alinhados à direita.

### 3.4 Espaço e forma
- Escala: 4, 8, 12, 16, 24, 32dp. Margem 16; entre cartões 12; entre blocos 24.
- Cantos: cartões 16, campos 12, diálogos 28; botões em pílula.
- Cartões: `surfaceContainerLow`, borda 1dp `outlineVariant`, sem sombra.
- Botão principal: altura mínima 56dp.

### 3.5 Componentes (`ui/common`)

| Componente | Função |
|---|---|
| `AppTopBar` | Título, voltar, ação |
| `BigButton` / `BottomActionBar` | Ação principal, com `heightIn(min = 56.dp)` |
| `SecondaryButton`, `DangerTextButton` | Ações secundárias e exclusão |
| `AppTextField` | Rótulo, ajuda, erro no campo, teclado e ação "Próximo" |
| `MoneyField` | Prefixo "R$", teclado decimal, usa `Money.parse` |
| `QuantityStepper` | `−` valor `+`, digitável |
| `MonthSelector` | `<` mês e ano `>` |
| `ChoiceList` / `PaymentGrid` | Seleção única com visto |
| `SummaryCard` | Título, valor grande, linhas |
| `ListRow` | Título, apoio, valor, selo; quebra em coluna com fonte grande |
| `AlertBanner` | Ícone + texto + toque; variações aviso e erro |
| `StatusBadge` | Ícone + texto |
| `EmptyState` | Ícone, frase, botão |
| `ConfirmDialog` | Título e **verbo do botão como parâmetro** (hoje é sempre "Excluir") |

### 3.6 Ícones
Vector drawables próprios em `res/drawable`, 24x24, traço 2dp, usados com `painterResource` e tingidos pelo `Icon` do Material 3. Substituem os emojis atuais.

`ic_home`, `ic_sales`, `ic_purchases`, `ic_products`, `ic_cash`, `ic_card`, `ic_settings`, `ic_back`, `ic_add`, `ic_remove`, `ic_delete`, `ic_search`, `ic_calendar`, `ic_chevron_left`, `ic_chevron_right`, `ic_expand`, `ic_check`, `ic_warning`, `ic_error`, `ic_pix`, `ic_money`, `ic_backup`, `ic_restore`.

`ic_pix` é um desenho genérico, sem copiar a marca. Destino selecionado: indicador em pílula + rótulo em negrito.

## 4. Acessibilidade

**Toque**
- Alvo mínimo 48x48dp (`minimumInteractiveComponentSize`), 8dp entre alvos; principais 56dp.
- Linha ou cartão inteiro é clicável; nada só por deslizar ou toque longo.

**TalkBack**
- Ícone com texto ao lado: `contentDescription = null`. Ícone sozinho: descrição com ação e objeto ("Aumentar quantidade de Arroz", "Próximo mês", "Ajustes").
- Linhas usam `semantics(mergeDescendants = true)`: "Atacadão, 24 de dezembro, cartão Nubank, 300 reais em 3 vezes".
- Títulos com `heading()`. Seleções com `selectable`/`toggleable` e `Role`.
- Datas faladas por extenso; "3x" falado "3 vezes"; valor negativo falado "negativo".
- Erros e confirmações em `liveRegion`; ao falhar o salvar, rolar e focar o primeiro campo com erro.
- `Snackbar` com "Desfazer" fica até ser fechado quando houver leitor de tela.

**Fonte grande (até 200%)**
- Toda tela rola; sem altura fixa (só `heightIn`); sem `maxLines = 1` em valores ou rótulos de ação.
- Acima de 1,3x (`LocalDensity.current.fontScale`): linhas "texto | valor" viram coluna, Qtd./Custo empilham, pagamento em 1 coluna, botão flutuante vira botão fixo de largura total.
- Exceção: rótulos da barra inferior limitados a 1,3x para não cortar (descrição completa no TalkBack).

**Cor e movimento**
- Situação sempre com ícone e palavra; negativo sempre com "-" e "Negativo"; erro com ícone e mensagem.
- Sem animação essencial nem avisos que somem com informação que não esteja na tela.

## 5. Textos

Frases curtas, "você", sem jargão. Botão diz o que faz: "Salvar compra", nunca "OK" (exceto no calendário, "Escolher").

| Evitar | Usar |
|---|---|
| SKU, item | Produto |
| Fluxo de caixa | Caixa |
| Conta a receber | Fiado a receber |
| Inserir / Deletar | Adicionar / Excluir |

Formatos: `R$ 1.234,56`, `24/12/2026`, "Janeiro de 2027".

## 6. Estados vazios

| Tela | Texto | Botão |
|---|---|---|
| Início, sem dados | "Comece cadastrando seu cartão." | Cadastrar cartão |
| Cartões | "Nenhum cartão ainda. Cadastre com um apelido; não pedimos o número." | Novo cartão |
| Compras sem cartão | "Antes da primeira compra, cadastre um cartão." | Cadastrar cartão |
| Compras | "Nenhuma compra registrada." | Nova compra |
| Faturas | "Nada a pagar neste mês." | Próximo mês com fatura |
| Produtos | "Nenhum produto. Eles entram sozinhos quando você registra uma compra." | Novo produto |
| Busca | "Nada encontrado para “x”." | Limpar busca |
| Vendas | "Nenhuma venda ainda." | Nova venda |
| Fiado | "Ninguém está devendo." | — |
| Despesas | "Nenhuma despesa neste mês." | Nova despesa |
| 12 meses | "Registre compras, vendas e despesas para ver a previsão." | Ver despesas |

## 7. Erros

Dizem o que houve e como resolver, junto ao campo, sem apagar o que foi digitado.

| Caso | Texto |
|---|---|
| Apelido vazio | "Dê um apelido ao cartão." |
| Dia inválido | "Use um dia de 1 a 31." |
| Dias iguais | "Fechamento e vencimento precisam ser em dias diferentes." |
| Valor inválido | "Digite um valor, como 25,90." |
| Fornecedor vazio | "De quem você comprou?" |
| Produto incompleto | "Falta o nome, a quantidade ou o custo." |
| Parcelas | "Escolha de 1 a 48 parcelas." |
| Excluir cartão com compras | "Também serão apagados: N compras deste cartão, as parcelas e os pagamentos das faturas." |
| Falha ao salvar | "Não foi possível salvar. Tente de novo." |
| Backup inválido | "Este arquivo não é um backup do Balcão. Nada foi alterado." |
| Falha no backup | "O backup não foi salvo. Tente outra pasta." |

Confirmações: título com o objeto ("Excluir a compra de Atacadão?"), consequência ("As 3 parcelas também serão excluídas."), botões "Cancelar" e "Excluir".

## 8. Implementação por etapas

1. **Agora:** tema claro/escuro, tipografia, ícones, componentes, barra e textos nas telas existentes.
2. Caixa > Faturas e Início.
3. Produtos.
4. Vendas e Fiado.
5. 12 meses, Despesas, alertas e backup (o backup pode ser antecipado, pois protege os dados).

Cada etapa é conferida no celular em: tema claro e escuro, fonte máxima, TalkBack e uso com uma mão.

## 9. Decisões de negócio pendentes

Padrão sugerido entre parênteses.

1. Marcar fatura e despesa como paga? (sim; necessário para limite disponível)
2. Quantos dias antes avisar o vencimento? (3)
3. Quantidade que conta como estoque baixo? (5, ajustável por produto)
4. Vender sem estoque? (permitir com aviso)
5. Venda avulsa, sem produto? (sim)
6. Venda no débito/crédito tem taxa e prazo para cair? (configurável; começa sem taxa, na data da venda)
7. Fiado exige nome do cliente? (sim)
8. Caixa começa de um saldo informado? (sim)
9. O que acontece com o custo quando o mesmo produto é comprado por outro valor? (usa o último custo)
