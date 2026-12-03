-- Operadores da aplicação. Não há cadastro público: usuários são criados
-- pelo bootstrap configurado por variáveis de ambiente (ver README).
create table app_user (
    id            uuid         primary key default gen_random_uuid(),
    username      varchar(64)  not null,
    password_hash varchar(255) not null,
    display_name  varchar(120),
    enabled       boolean      not null default true,
    created_at    timestamptz  not null default now(),

    constraint app_user_username_uk unique (username),
    -- Usernames são normalizados para minúsculas pela aplicação.
    constraint app_user_username_format_ck check (username ~ '^[a-z0-9._-]{3,64}$')
);
