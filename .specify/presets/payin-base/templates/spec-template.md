
## Matriz de casos de borda *(obrigatória, preset payin-base)*

Cada linha vira um cenário Given/When/Then. Quando não se aplica, escreva `Não se aplica` e o motivo.

| Caso | Situação nesta feature | Comportamento esperado | Cenário |
|---|---|---|---|
| Duplicidade | [mesma requisição ou evento duas vezes] | | |
| Timeout | [dependência não responde] | | |
| Ordem de eventos | [evento chega fora de ordem] | | |
| Falha parcial | [uma escrita passa e a outra não] | | |
| Valores-limite | [zero, máximo, moeda sem centavos] | | |
| Concorrência | [duas operações no mesmo recurso] | | |

## Eventos de domínio *(obrigatória, preset payin-base)*

| Evento | Novo ou alterado | Transição de estado |
|---|---|---|

## Métricas de negócio *(obrigatória, preset payin-base)*

| Indicador do catálogo | Impacto | Mudança no catálogo |
|---|---|---|

## Dados pessoais *(obrigatória, preset payin-base)*

| Dado | Finalidade | Como é excluído |
|---|---|---|
