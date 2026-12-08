-- Avaliação gravada por um agente de IA externo (via MCP), sem revisão prévia do operador.
alter table avaliacao
    drop constraint avaliacao_origem_ck,
    add constraint avaliacao_origem_ck check (origem in ('MANUAL', 'ASSISTIDA_IA', 'AGENTE_IA'));
