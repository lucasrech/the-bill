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

## Estrutura

```
app/src/main/java/com/lucasrech/thebill/
├── data/       banco de dados e repositórios
├── domain/     regras de negócio
├── ui/         telas (home, cards, purchases, stock, sales, cashflow)
├── backup/     backup e restauração
└── notifications/  alertas
docs/           requisitos e etapas
.github/        automação do APK
```
