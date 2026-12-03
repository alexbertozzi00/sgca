-- Catálogo de metodologias de classificação. O sistema pode ter N metodologias,
-- cada uma com suas próprias versões, classes, atributos e vocabulários.
-- O catálogo é global (não personalizável por usuário) e gerido por migrations.
-- Cada avaliação (fase 2) referenciará exatamente uma methodology_version.

create table methodology (
    id          uuid         primary key default gen_random_uuid(),
    code        varchar(40)  not null,
    name        varchar(120) not null,
    description text         not null,
    created_at  timestamptz  not null default now(),

    constraint methodology_code_uk unique (code),
    constraint methodology_code_ck check (code ~ '^[A-Z][A-Z0-9_]*$')
);

create table methodology_version (
    id                uuid         primary key default gen_random_uuid(),
    methodology_id    uuid         not null references methodology (id),
    version           varchar(20)  not null,
    status            varchar(20)  not null,
    -- Referência imutável à especificação versionada no repositório.
    specification_ref varchar(255) not null,
    created_at        timestamptz  not null default now(),

    constraint methodology_version_version_uk unique (methodology_id, version),
    constraint methodology_version_status_ck check (status in ('RASCUNHO', 'ATIVA', 'DESCONTINUADA'))
);

-- No máximo uma versão vigente por metodologia.
create unique index methodology_version_single_active_ux
    on methodology_version (methodology_id)
    where status = 'ATIVA';

create table threat_level (
    id                     uuid        primary key default gen_random_uuid(),
    methodology_version_id uuid        not null references methodology_version (id),
    code                   varchar(40) not null,
    ordinal                smallint    not null,
    name                   varchar(60) not null,
    description            text        not null,
    color                  varchar(7)  not null,

    constraint threat_level_code_uk unique (methodology_version_id, code),
    constraint threat_level_ordinal_uk unique (methodology_version_id, ordinal),
    -- Alvo de FKs compostas (fase 2) que garantem que o nível pertence
    -- à mesma metodologia da avaliação.
    constraint threat_level_methodology_id_uk unique (methodology_version_id, id),
    constraint threat_level_code_ck check (code ~ '^[A-Z][A-Z0-9_]*$'),
    constraint threat_level_ordinal_ck check (ordinal > 0),
    constraint threat_level_color_ck check (color ~ '^#[0-9A-F]{6}$')
);

create table attribute_definition (
    id                     uuid        primary key default gen_random_uuid(),
    methodology_version_id uuid        not null references methodology_version (id),
    code                   varchar(40) not null,
    name                   varchar(60) not null,
    description            text        not null,
    display_order          smallint    not null,
    min_score              smallint    not null,
    max_score              smallint    not null,

    constraint attribute_definition_code_uk unique (methodology_version_id, code),
    constraint attribute_definition_order_uk unique (methodology_version_id, display_order),
    constraint attribute_definition_methodology_id_uk unique (methodology_version_id, id),
    constraint attribute_definition_code_ck check (code ~ '^[A-Z][A-Z0-9_]*$'),
    constraint attribute_definition_range_ck check (min_score < max_score)
);

-- Vocabulários controlados da metodologia (contenção, comportamento, estado).
create table methodology_option (
    id                     uuid        primary key default gen_random_uuid(),
    methodology_version_id uuid        not null references methodology_version (id),
    category               varchar(30) not null,
    code                   varchar(40) not null,
    name                   varchar(60) not null,
    display_order          smallint    not null,

    constraint methodology_option_code_uk unique (methodology_version_id, category, code),
    constraint methodology_option_order_uk unique (methodology_version_id, category, display_order),
    constraint methodology_option_category_ck check (category in ('CONTENCAO', 'COMPORTAMENTO', 'ESTADO_AMEACA')),
    constraint methodology_option_code_ck check (code ~ '^[A-Z][A-Z0-9_]*$')
);

-- Domínios afetados: catálogo global e expansível.
create table domain (
    id            uuid        primary key default gen_random_uuid(),
    code          varchar(40) not null,
    name          varchar(60) not null,
    display_order smallint    not null,
    active        boolean     not null default true,

    constraint domain_code_uk unique (code),
    constraint domain_code_ck check (code ~ '^[A-Z][A-Z0-9_]*$')
);
