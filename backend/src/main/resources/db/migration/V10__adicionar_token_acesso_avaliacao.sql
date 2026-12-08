-- Token de acesso pessoal com que um agente de IA gravou a avaliação (origem AGENTE_IA, via MCP).
-- Revogar o token apaga a linha de token_acesso: a avaliação continua, só sem a referência.
alter table avaliacao
    add column token_acesso_id uuid,
    add constraint avaliacao_token_acesso_fk foreign key (token_acesso_id)
        references token_acesso (id) on delete set null,
    add constraint avaliacao_token_acesso_ck check (token_acesso_id is null or origem = 'AGENTE_IA');

-- Usado pelo "on delete set null" ao revogar um token.
create index avaliacao_token_acesso_ix on avaliacao (token_acesso_id);
