# Requisitos

## Problema
O dono de um pequeno comércio compra mercadorias parceladas em vários cartões e
perde o controle do que vai pagar nos próximos meses.

## Funções
1. **Cartões:** apelido, fechamento, vencimento e limite.
2. **Compras:** data, fornecedor, itens, quantidade, custo, cartão e parcelas, com entrada no estoque.
3. **Estoque:** quantidade, custo, preço de venda e alerta de estoque baixo.
4. **Vendas:** dinheiro, Pix, débito, crédito ou fiado (à vista ou parcelado), com baixa no estoque.
5. **Fluxo de caixa:** entradas, faturas por cartão, outras despesas e saldo previsto para 12 meses.
6. **Alertas:** fatura perto de vencer e mês com saldo negativo.

## Regras
- Compra no dia do fechamento ou depois vai para a fatura seguinte.
- A fatura sugerida pode ser ajustada manualmente na compra (os bancos variam).
- Um só usuário, funcionando sem internet.
- Backup e restauração em arquivo.
- Nunca pedir número ou senha de cartão.
- Valores guardados em centavos.
- Interface em português, com telas simples e botões grandes.

## Etapas
Marcadas só depois do teste no celular.

- [x] 0. Preparação do repositório
- [ ] 1. Cartões e compras (implementada, aguardando teste no celular)
- [ ] 2. Previsão das faturas (implementada, aguardando teste no celular)
- [ ] 3. Estoque (implementada, aguardando teste no celular)
- [ ] 4. Vendas (implementada, aguardando teste no celular)
- [ ] 5. Fluxo de caixa completo (implementada, aguardando teste no celular)

Também aguardando teste: início com alertas, backup e restauração, avisos no celular e novo visual.

## Ajustes pedidos (foco: cartões)
- Início é um painel só dos cartões; avisos podem ser ocultados (X ou deslizar).
- Calendário mensal e anual com as faturas no dia do vencimento.
- Barra inferior: Início, Calendário, Compras, Produtos, Mais (Vendas, Caixa, Cartões, Ajustes).
- Relatório de balanço em PDF, por período mensal, enviado pelo menu de compartilhar do Android.
- Vendas na barra inferior (Produtos passou para "Mais").
- Sem venda fiado.
- Compra pode ser paga por "Outros" (fora do cartão): à vista, na data da compra.
- A fatura da 1ª parcela é sempre calculada pelo fechamento do cartão.
