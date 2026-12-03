-- Catálogo de metodologias de classificação. O sistema pode ter N metodologias,
-- cada uma com suas próprias versões, classes, atributos e vocabulários.
-- O catálogo é global (não personalizável por usuário) e gerido por migrations.
-- Cada avaliação referencia exatamente uma versao_metodologia.

create table metodologia (
    id        uuid         primary key default gen_random_uuid(),
    codigo    varchar(40)  not null,
    nome      varchar(120) not null,
    descricao text         not null,
    criado_em timestamptz  not null default now(),

    constraint metodologia_codigo_uk unique (codigo),
    constraint metodologia_codigo_ck check (codigo ~ '^[A-Z][A-Z0-9_]*$')
);

create table versao_metodologia (
    id                       uuid         primary key default gen_random_uuid(),
    metodologia_id           uuid         not null references metodologia (id),
    versao                   varchar(20)  not null,
    status                   varchar(20)  not null,
    -- Referência imutável à especificação versionada no repositório.
    referencia_especificacao varchar(255) not null,
    criado_em                timestamptz  not null default now(),

    constraint versao_metodologia_versao_uk unique (metodologia_id, versao),
    constraint versao_metodologia_status_ck check (status in ('RASCUNHO', 'ATIVA', 'DESCONTINUADA'))
);

-- No máximo uma versão vigente por metodologia.
create unique index versao_metodologia_unica_ativa_ux
    on versao_metodologia (metodologia_id)
    where status = 'ATIVA';

create table nivel_ameaca (
    id                    uuid        primary key default gen_random_uuid(),
    versao_metodologia_id uuid        not null references versao_metodologia (id),
    codigo                varchar(40) not null,
    ordem                 smallint    not null,
    nome                  varchar(60) not null,
    descricao             text        not null,
    cor                   varchar(7)  not null,

    constraint nivel_ameaca_codigo_uk unique (versao_metodologia_id, codigo),
    constraint nivel_ameaca_ordem_uk unique (versao_metodologia_id, ordem),
    -- Alvo de FKs compostas que garantem que o nível pertence
    -- à mesma versão de metodologia da avaliação.
    constraint nivel_ameaca_metodologia_id_uk unique (versao_metodologia_id, id),
    constraint nivel_ameaca_codigo_ck check (codigo ~ '^[A-Z][A-Z0-9_]*$'),
    constraint nivel_ameaca_ordem_ck check (ordem > 0),
    constraint nivel_ameaca_cor_ck check (cor ~ '^#[0-9A-F]{6}$')
);

create table atributo (
    id                    uuid        primary key default gen_random_uuid(),
    versao_metodologia_id uuid        not null references versao_metodologia (id),
    codigo                varchar(40) not null,
    nome                  varchar(60) not null,
    descricao             text        not null,
    ordem_exibicao        smallint    not null,
    nota_minima           smallint    not null,
    nota_maxima           smallint    not null,

    constraint atributo_codigo_uk unique (versao_metodologia_id, codigo),
    constraint atributo_ordem_uk unique (versao_metodologia_id, ordem_exibicao),
    constraint atributo_metodologia_id_uk unique (versao_metodologia_id, id),
    constraint atributo_codigo_ck check (codigo ~ '^[A-Z][A-Z0-9_]*$'),
    constraint atributo_faixa_ck check (nota_minima < nota_maxima)
);

-- Vocabulários controlados da metodologia (contenção, comportamento, estado).
create table opcao_metodologia (
    id                    uuid        primary key default gen_random_uuid(),
    versao_metodologia_id uuid        not null references versao_metodologia (id),
    categoria             varchar(30) not null,
    codigo                varchar(40) not null,
    nome                  varchar(60) not null,
    ordem_exibicao        smallint    not null,

    constraint opcao_metodologia_codigo_uk unique (versao_metodologia_id, categoria, codigo),
    constraint opcao_metodologia_ordem_uk unique (versao_metodologia_id, categoria, ordem_exibicao),
    constraint opcao_metodologia_categoria_ck check (categoria in ('CONTENCAO', 'COMPORTAMENTO', 'ESTADO_AMEACA')),
    constraint opcao_metodologia_codigo_ck check (codigo ~ '^[A-Z][A-Z0-9_]*$')
);

-- Domínios afetados: catálogo global e expansível.
create table dominio (
    id             uuid        primary key default gen_random_uuid(),
    codigo         varchar(40) not null,
    nome           varchar(60) not null,
    ordem_exibicao smallint    not null,
    ativo          boolean     not null default true,

    constraint dominio_codigo_uk unique (codigo),
    constraint dominio_codigo_ck check (codigo ~ '^[A-Z][A-Z0-9_]*$')
);
