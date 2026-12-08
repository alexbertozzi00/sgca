-- Tokens de acesso pessoais, usados por agentes de IA externos (MCP) no header Authorization: Bearer.
-- Só o hash SHA-256 é gravado: o token em claro aparece uma única vez, na resposta da criação.
-- Revogar um token apaga a linha.
create table token_acesso (
    id            uuid        primary key default gen_random_uuid(),
    usuario_id    uuid        not null references usuario (id) on delete cascade,
    nome          varchar(80) not null,
    prefixo       varchar(16) not null,
    hash          varchar(64) not null,
    criado_em     timestamptz not null,
    ultimo_uso_em timestamptz,

    constraint token_acesso_hash_uk unique (hash),
    constraint token_acesso_nome_ck check (length(btrim(nome)) > 0)
);

create index token_acesso_usuario_idx on token_acesso (usuario_id);
