-- Operadores da aplicação. Não há cadastro público: usuários são criados
-- pelo bootstrap configurado por variáveis de ambiente (ver README).
create table usuario (
    id            uuid         primary key default gen_random_uuid(),
    login         varchar(64)  not null,
    senha_hash    varchar(255) not null,
    nome_exibicao varchar(120),
    ativo         boolean      not null default true,
    criado_em     timestamptz  not null default now(),

    constraint usuario_login_uk unique (login),
    -- Logins são normalizados para minúsculas pela aplicação.
    constraint usuario_login_formato_ck check (login ~ '^[a-z0-9._-]{3,64}$')
);
