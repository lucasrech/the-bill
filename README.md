# The Bill

Controle de caixa, estoque e vendas para um pequeno comércio, com previsão das faturas dos cartões.

Kotlin + Jetpack Compose · Android 8.0 ou superior · [Requisitos e etapas](docs/requisitos.md)

## Configurar a assinatura (uma única vez)

1. Aba **Actions** → **Criar chave de assinatura** → **Run workflow**.
2. Abra a execução e baixe o arquivo `chave-de-assinatura` (some em 1 dia).
3. Em **Settings → Secrets and variables → Actions**, crie dois secrets com o conteúdo dos arquivos:
   - `KEYSTORE_BASE64`
   - `KEYSTORE_PASSWORD`
4. **Guarde os dois arquivos em local seguro.** Sem a mesma chave, o app não atualiza por cima
   e seria preciso desinstalar, perdendo os dados sem backup.
5. Apague o arquivo baixável na página da execução.

## Instalar no celular

1. **Actions → Build APK → Run workflow** (depois disso, roda a cada mudança na `main`).
2. No celular, abra **Releases** e baixe o `.apk`.
3. Se o Bloqueador automático da Samsung impedir, desative só para instalar e religue depois.

## O que o app faz

- **Início:** alertas, faturas a pagar, saldo previsto do mês, estoque baixo e atalho para nova venda.
- **Vendas:** dinheiro, Pix, débito, crédito e fiado, com baixa no estoque.
- **Compras:** parceladas no cartão, com entrada no estoque.
- **Produtos:** quantidade, custo, preço de venda e aviso de estoque baixo.
- **Caixa:** previsão de 12 meses, faturas e outras despesas.
- **Ajustes:** backup, restauração e avisos no celular.

## Atualizar sem perder dados

Instale o APK novo **por cima** do app, sem desinstalar. Na primeira abertura o banco é convertido, e uma
cópia do anterior fica guardada dentro do app. Essa cópia some se o app for desinstalado: faça o backup
em **Ajustes** e guarde o arquivo fora do celular.

## Estrutura

```
app/src/main/java/com/lucasrech/thebill/
├── data/           local (banco e migração) e repository
├── domain/         model, repository (contratos), usecase e backup
├── ui/             nav, theme, common e telas (home, cards, purchases, invoices,
│                   stock, sales, cashflow, settings)
├── backup/         salvar e restaurar o banco
└── notifications/  avisos diários
app/src/test/       testes das regras de negócio
docs/               requisitos, plano, arquitetura e design
.github/            automação do APK
```
