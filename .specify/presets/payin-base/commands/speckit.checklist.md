---
description: Generate a custom checklist for the current feature, focused on payments by default.
strategy: wrap
---

{CORE_TEMPLATE}

## Foco padrão da organização (preset payin-base)

Se a entrada do usuário não indicar outro tema, gere `checklists/payments.md` com itens que avaliem a **qualidade
dos requisitos** nestas cinco áreas:

1. **Idempotência**: chave, janela de validade, corpo divergente e resposta repetida estão definidos?
2. **Concorrência**: há versão esperada e resultado definido para duas operações simultâneas?
3. **Consistência eventual**: o atraso aceito e o que o cliente vê nesse intervalo estão definidos?
4. **Falhas de provedor**: timeout, retentativa, resposta ambígua e consulta de status têm regra?
5. **Privacidade**: cada dado pessoal tem finalidade, local e forma de exclusão?

Os itens são marcados por quem revisa, nunca pelo agente.
