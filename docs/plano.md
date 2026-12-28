# Plano até a versão final

> Atualização: cada pagamento de fatura é um registro próprio (banco v3). Ao excluir ou alterar uma compra já paga, o usuário escolhe manter ou desfazer o pagamento. Saldo informado hoje é o valor que se tem agora.

Base: `analise-requisitos.md`, `arquitetura.md` e `design.md`. **Onde houver conflito, este arquivo vale.**

## Decisões finais
- Quantidade em milésimos (`Long`), unidade do produto `un`, `kg` ou `m` (`un` só inteiro). A migração multiplica as quantidades já salvas por 1000. Vale em vez do `Int` da arquitetura. Total de linha = quantidade × preço, arredondando meio centavo para cima.
- Custo do produto: o da compra mais recente (sem média ponderada, sem ratear juros).
- Navegação: Início, Vendas, Compras, Produtos, Caixa (abas 12 meses, Faturas, Despesas). Cartões e Ajustes abrem pelo Início e por Faturas.
- Venda sem estoque: avisa e permite. Venda avulsa sem produto: fora.
- Dinheiro, Pix e débito entram no dia. Crédito: parcela i em data + i meses, sem taxa. Fiado exige nome, só conta ao marcar recebido; atrasado não entra na previsão.
- Fatura é paga por inteiro (com desfazer). Vendas se excluem (com confirmação), sem cancelamento parcial.
- Alerta 3 dias antes (configurável). Estoque baixo por produto, 5 em produtos novos.
- Fora desta versão: taxas de maquininha, pagamento parcial, entradas avulsas, estimativa de vendas.

## Segurança dos dados
Há dados no celular. A migração não apaga nada, roda em transação e copia o banco antes. O SQL da migração é testado sobre um banco v1 de exemplo.

## Execução
1. Fundação: engenharia (contratos, regras com testes, dados e migração) e design (tema, componentes, ícones) em paralelo.
2. Áreas em paralelo: compras/cartões/faturas; produtos/vendas; caixa/despesas; ajustes/backup/alertas.
3. Integração, revisão independente, build no GitHub Actions e PR.
