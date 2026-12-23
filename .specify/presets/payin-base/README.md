# speckit-payin

Preset `payin-base` do GitHub Spec Kit (ADR-0034): acrescenta aos templates centrais os princípios, as seções
obrigatórias e o foco de checklist dos serviços de pagamento.

```bash
task service:preset          # no payin-infra: instala a versão fixada no repositório atual
specify preset resolve spec-template
```

| Artefato | Acréscimo |
|---|---|
| Constituição | Dinheiro em unidades mínimas, idempotência, eventos imutáveis, dados sensíveis, teste antes, catálogo de métricas |
| Spec | Matriz de casos de borda, eventos de domínio, métricas de negócio, dados pessoais |
| Plano | ADRs, contratos, streams e projeções, instrumentação, plano de testes |
| Tarefas | Ordem de contrato e teste, índice e quickstart no fim |
| Checklist | Pagamentos: idempotência, concorrência, consistência eventual, provedores, privacidade |

Teste: `bash tests/run.sh` (precisa do `specify`). O merge na `main` cria a tag da versão do `preset.yml`.
