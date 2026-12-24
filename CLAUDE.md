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
- `data/local`, `data/repository`: banco de dados (esquema e migração) e implementações SQLite
- `domain/model`, `domain/repository`, `domain/usecase`, `domain/backup`: modelos, contratos e regras de negócio
- `ui/nav`: telas possíveis e contratos de navegação (`Screen`, `Navigator`, `AppGraph`)
- `ui/theme`, `ui/common`: tema e componentes
- `ui/<área>`: telas (`home` também tem a barra inferior e a pilha de telas)
- `backup`, `notifications`: backup em arquivo e alertas
- `docs/`: `requisitos.md`, `plano.md` (decisões), `arquitetura.md`, `design.md`
