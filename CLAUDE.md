# The Bill

App Android (Kotlin + Jetpack Compose) de caixa, estoque e vendas. Requisitos em `docs/requisitos.md`.

## Como trabalhar
- Responder em português, de forma direta.
- O usuário só tem iPad e Galaxy S24+ (sem PC): fazer as mudanças direto no repositório.
- Decidir os detalhes técnicos; perguntar apenas sobre regras do negócio ou algo arriscado.
- Uma etapa por vez. Só avançar depois do teste no celular.
- Criar testes para parcelas e datas.
- Em cada entrega, resumir o que mudou e o que testar.

## Regras de código
- Dinheiro sempre em centavos (`Long`).
- Regras de negócio em `domain/`, sem dependência do Android, para serem testáveis.
- Nunca versionar chaves ou senhas.
- Build e testes rodam no GitHub Actions (`./gradlew testDebugUnitTest assembleDebug`).

## Pastas (`app/src/main/java/com/lucasrech/thebill/`)
- `data/local`, `data/repository`: banco de dados e acesso
- `domain/model`, `domain/usecase`: regras de negócio
- `ui/<tela>`: telas
- `backup`, `notifications`: backup em arquivo e alertas
