# Análise de requisitos até a versão final

Complementa `requisitos.md`. Usuário único, só no celular (Galaxy S24+), sem internet.
**PADRÃO** = decisão adotada para uma dúvida de negócio; **[config]** = ajustável no app.

## 1. Estado atual

Pronto: cartões (criar, editar, excluir sem compras) e compras parceladas (criar, ver, excluir), com ajuste manual da 1ª fatura.

Lacunas que afetam as próximas etapas:
- Itens guardam só o nome digitado: não há cadastro de produto.
- Quantidade é inteira: não atende kg nem metro.
- `onUpgrade` está vazio: a primeira mudança no banco precisa de migração sem perda de dados.
- O total cobrado pode diferir da soma dos itens (juros, desconto): falta ratear no custo.
- Não há edição de compra, pagamento de fatura nem backup.

## 2. Regras gerais

- R1. Dinheiro em centavos (`Long`). Quantidade em milésimos (`Long`), unidade `un`, `kg` ou `m`; `un` só aceita inteiro. Quantidade × preço arredonda para o centavo mais próximo (metade para cima).
- R2. Divisão em parcelas: a soma é sempre igual ao total; sobras nas primeiras.
- R3. Previsto e realizado são separados: fatura, fiado, maquininha e despesa só viram realizado quando pagos ou recebidos.
- R4. Toda operação que afeta estoque e dinheiro é gravada em uma única transação.
- R5. Excluir ou cancelar pede confirmação e informa o efeito (estoque, faturas, saldo).
- R6. Nunca pedir número ou senha de cartão.

## 3. Casos de uso e critérios de aceite

### UC1. Previsão das faturas
- Lista 12 meses (atual + 11), por cartão e total geral.
- Tocar na fatura mostra as parcelas (fornecedor, n/total, valor) e a soma confere.
- Situação: aberta, fechada, paga, paga em parte ou vencida.
- Cartão mostra limite, usado (tudo que falta pagar, inclusive parcelas futuras) e disponível. Compra acima do disponível avisa, sem bloquear.

### UC2. Pagar fatura
- "Marcar como paga" sugere o valor pendente e a data de hoje; os dois são editáveis.
- Pagamento é um registro (cartão, mês, valor, data). Pendente = total − pagamentos.
- Pagamento pode ser desfeito.
- Compras anteriores ao app: cadastrar com a data real, opção "já está no estoque / não entrar no estoque" e "parcelas vencidas já pagas" (não mexem no saldo se anteriores ao saldo inicial).

### UC3. Editar ou excluir compra
- Editar data, cartão, fornecedor, itens, total e parcelas. Faturas e estoque são recalculados pela diferença.
- Mudar data ou cartão recalcula a 1ª fatura; o app mostra a nova antes de salvar. Sem mudar data, cartão, total ou parcelas, as parcelas ficam como estão (mesmo que os dias do cartão tenham mudado).
- Excluir remove parcelas e retira do estoque o que entrou.
- Se parte já foi vendida e o estoque ficaria negativo: avisar, listar os produtos e pedir confirmação.
- Se afeta fatura paga: avisar. Os pagamentos ficam; a diferença vira pendente ou crédito para a fatura seguinte.

### UC4. Estoque
- Produto: nome, unidade, quantidade, custo, preço de venda, estoque mínimo.
- Na compra, escolher produto existente ou criar na hora; nomes iguais (sem diferenciar maiúsculas e acentos) são sugeridos.
- Migração: itens já cadastrados viram produtos (agrupados por nome) com as quantidades compradas.
- Ajuste manual (contagem, perda, consumo) com motivo e histórico; não gera dinheiro.
- Lista com busca e filtro "estoque baixo" (quantidade ≤ mínimo).
- Produto com movimentação não é excluído, só arquivado.

### UC5. Venda
- Itens (busca, quantidade, preço sugerido e editável), desconto, forma de pagamento, data.
- Formas: dinheiro, Pix, débito, crédito (1 a 12x) e fiado (à vista com data, ou parcelado).
- Dinheiro: campo opcional "valor recebido" mostra o troco.
- Uma venda tem uma forma de pagamento; fiado aceita entrada (dinheiro ou Pix).
- Grava o custo de cada item no momento da venda, para o lucro não mudar depois.
- Salvar baixa o estoque.

### UC6. Editar ou cancelar venda
- Cancelar devolve os itens ao estoque, remove recebimentos previstos e mantém a venda no histórico como cancelada.
- Se já houve dinheiro recebido: perguntar "devolveu o dinheiro?". Se sim, lança saída na data de hoje.
- Editar: permitido enquanto não houver recebimento de fiado; depois, cancelar e refazer.

### UC7. Fiado
- Venda fiado exige nome do cliente (telefone opcional).
- Tela "A receber": por cliente, com vencidos em destaque.
- Receber total ou parte, informando valor, data e dinheiro ou Pix. Parte abate as parcelas mais antigas.
- Recebimento pode ser desfeito. Não aceita valor maior que a dívida.
- Dívida pode ser dada como perdida: sai da previsão, não devolve estoque.

### UC8. Outras despesas e entradas
- Despesa: descrição, categoria, valor, vencimento, paga ou não; única ou mensal.
- Editar/excluir mensal: "só esta" ou "esta e as próximas". Pagas não mudam.
- Entrada avulsa (aporte) e saída avulsa (retirada do dono).

### UC9. Fluxo de caixa de 12 meses
- Informar saldo inicial e sua data (dinheiro + banco somados).
- Saldo atual = saldo inicial + realizado desde a data. O que é anterior não conta.
- Por mês: saldo de abertura, entradas, faturas por cartão, despesas e saldo previsto (acumulado).
- Vencidos e não pagos (faturas, despesas) entram no mês atual.
- Tocar no mês mostra o detalhe, e a soma confere com o total.
- "Ajustar saldo" cria um lançamento de correção, sem apagar histórico.

### UC10. Alertas
- Fatura com valor pendente a N dias do vencimento (**[config]**, padrão 3) e no dia.
- Mês dos próximos 12 com saldo previsto negativo: destaque no início e no fluxo; notificação uma vez, repetida só se piorar ou surgir outro mês.
- Notificações precisam de permissão (Android 13+); negada, os avisos continuam dentro do app.
- Continuam após reiniciar o celular; horário padrão 9h, aproximado.

### UC11. Backup e restauração
- Gera um único arquivo, com versão do formato, onde o usuário escolher (ex.: Drive).
- Restaurar valida o arquivo, mostra data e quantidades, avisa que substitui tudo e faz antes uma cópia de segurança. Arquivo inválido não altera nada.
- Aceita arquivos de versões antigas do app.
- Lembrete se passaram 7 dias sem backup (**[config]**).

## 4. Dúvidas de negócio e padrões adotados

| Dúvida | PADRÃO | Config |
|---|---|---|
| Vender sem estoque? | Avisar e permitir após confirmar; quantidade negativa fica em destaque | Sim: bloquear |
| Custo com preços diferentes | Custo médio ponderado; com estoque zero ou negativo, vale o da última compra | Não |
| Juros ou desconto na compra | Rateados no custo dos itens pelo valor | Não |
| Excluir compra muda o custo? | Recalcula o custo médio; vendas feitas mantêm o custo gravado | Não |
| Preço de produto novo | Obrigatório só ao vender; sugerir custo + margem | Margem, padrão 0% (sem sugestão) |
| Quando cai o débito? | Próximo dia útil (ignora feriados) | Dias |
| Quando cai o crédito? | Cada parcela a cada 30 dias (cenário conservador) | Sim: antecipado em 1 dia útil |
| Taxa da maquininha | 0% até o usuário informar; venda guarda bruto, taxa e líquido; o caixa usa o líquido | Débito, crédito à vista, parcelado e antecipado |
| Juros para o cliente | Não calcula; o preço pode ser editado | Não |
| Maquininha: confirmar recebimento? | Automático na data prevista | Não |
| Pix e dinheiro | Entram na hora | Não |
| Fiado conta na previsão? | Sim, na data combinada; vencido e não recebido sai da previsão e fica em "Atrasados" | Sim |
| Vendas futuras na previsão? | Não entram; só o já registrado | Estimativa mensal, desligada, mostrada separada |
| Vencimento de fatura em fim de semana | Mantém a data do cartão | Não |
| Pagamento parcial da fatura | O restante segue pendente; juros do banco são lançados como despesa | Não |
| Venda ou compra com data passada | Permitida; data futura não | Não |
| Despesa mensal no dia 31 | Último dia nos meses curtos | Não |

Sem a estimativa de vendas, meses futuros podem aparecer negativos mesmo com o negócio saudável. O app deve dizer: "considera apenas o que já está registrado".

Confirmar com o dono quando possível (os padrões permitem seguir): prazo e taxas reais da maquininha; se vende por peso ou metro; se vende sem ter registrado a compra.

## 5. Requisitos não funcionais

- Funciona em modo avião; sem permissão de internet.
- Alvos de toque ≥ 48 dp (ações principais 56 dp), contraste AA, fonte do sistema até 200% sem cortar texto, descrições para TalkBack, situação nunca indicada só por cor.
- Linguagem do comércio, ícones com rótulo (trocar os emojis atuais), tema claro e escuro.
- Venda comum em poucos toques: produto, quantidade, forma, salvar.
- Atualização do app nunca apaga dados.
- Testes em `domain/`: parcelas, datas, arredondamento, custo médio, estorno, previsão e migração dos dados.

## 6. Prioridades

Uma etapa por vez, com teste no celular antes da próxima.

1. **Previsão das faturas** (UC1, UC2), edição de compra (UC3, sem estoque) e a estrutura de migração.
2. **Backup e restauração** (UC11): antecipado para proteger os dados reais antes das mudanças maiores no banco.
3. **Estoque** (UC4), incluindo unidades e o efeito de editar/excluir compra.
4. **Vendas** (UC5, UC6, UC7).
5. **Fluxo de caixa** (UC8, UC9).
6. **Alertas** (UC10) e acabamento de design e acessibilidade.

Obrigatório na versão final: tudo acima. Pode ficar por último se preciso: estimativa de vendas, margem sugerida, baixa de dívida perdida.

## 7. Fora do escopo

Nota fiscal e cupom; integração com banco, maquininha ou Pix; leitura de código de barras; impressão; vários usuários, lojas ou aparelhos; nuvem e sincronização; contas bancárias separadas; devolução parcial de venda (cancelar e refazer); cálculo de juros e multa; impostos e contabilidade; feriados; publicação na Play Store.
