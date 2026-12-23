# kotlin-commons

Base dos serviços Kotlin do lab. Publicada no Package Registry deste projeto, com leitura sem credencial.

| Artefato | O que dá |
|---|---|
| `payin.commons:money` | `Money` em unidades mínimas, sem ponto flutuante (ADR-0021) |
| `payin.commons:service-starter` | 401/403 em `problem+json`, escopos, log JSON com `trace_id`, OTLP, `/status` |
| plugin `payin.kotlin-service` | Kotlin, lint, testes, SBOM e imagem por Jib |
| plugin `payin.kotlin-library` | O mesmo, com publicação no lugar da imagem |

## Usar num serviço

O `task service:new` do `payin-infra` já gera isto:

```kotlin
plugins { id("payin.kotlin-service") version "0.1.0" }
```

O plugin traz o `service-starter` na mesma versão. O serviço só declara `spring.application.name`.

- Escopo: `@PreAuthorize("hasAuthority('SCOPE_hello:read')")`.
- Testes com contêiner ficam em `src/integrationTest`.
- Todo padrão de `payin-defaults.properties` pode ser trocado no `application.yaml`.

## Desenvolver

```bash
gradle ktlintFormat ktlintCheck detekt test integrationTest
```

A versão sai dos Conventional Commits, e o merge na `main` publica. O filtro de idempotência da ADR-0020 entra com o event
store, na F4 (spec 008).
