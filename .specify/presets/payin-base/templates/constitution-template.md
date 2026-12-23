
## Princípios da organização (preset payin-base, inegociáveis)

Copie esta seção para a constituição do repositório sem enfraquecer nenhum item. Os princípios próprios do
repositório vêm depois.

### P1. Dinheiro em unidades mínimas

Todo valor monetário MUST ser inteiro (`Long`) na menor unidade da moeda, sempre com o código da moeda. Ponto
flutuante é proibido. (ADR-0021)

### P2. Escrita idempotente

Toda operação de escrita MUST ser idempotente: a mesma chave com o mesmo corpo devolve a mesma resposta; a mesma
chave com corpo diferente é recusada. (ADR-0021)

### P3. Eventos imutáveis

Eventos MUST NOT ser alterados nem apagados. Todo append MUST informar a versão esperada do stream. Eventos de
domínio e de integração são separados. (ADR-0032)

### P4. Nada sensível à vista

Cartão, documento, token e segredo MUST NOT aparecer em logs, traces, métricas ou eventos sem cifra. Dados
pessoais ficam no cofre de PII. (ADRs 0013, 0032)

### P5. Teste antes da implementação

Cada cenário de aceite MUST ter um teste que falha antes do código. Contratos são verificados no CI. (ADR-0026)

### P6. Métrica de negócio no catálogo

Indicador novo ou alterado MUST entrar no catálogo de métricas no mesmo ciclo. (ADR-0033)
