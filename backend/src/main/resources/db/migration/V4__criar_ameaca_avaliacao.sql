-- Ameaças e avaliações (fase 2). Uma ameaça é a entidade duradoura; cada avaliação
-- é um retrato imutável dela, feito em uma única versão de metodologia.

create table ameaca (
    id                 uuid         primary key default gen_random_uuid(),
    proprietario_id    uuid         not null references usuario (id),
    titulo             varchar(200) not null,
    descricao          text         not null,
    sistema_referencia varchar(200) not null,
    criado_em          timestamptz  not null,
    atualizado_em      timestamptz  not null,
    arquivado_em       timestamptz,

    constraint ameaca_titulo_ck check (length(btrim(titulo)) > 0),
    constraint ameaca_sistema_referencia_ck check (length(btrim(sistema_referencia)) > 0)
);

create index ameaca_proprietario_criado_ix on ameaca (proprietario_id, criado_em desc);

create table ameaca_dominio (
    ameaca_id  uuid not null references ameaca (id) on delete cascade,
    dominio_id uuid not null references dominio (id),

    primary key (ameaca_id, dominio_id)
);

create table avaliacao (
    id                    uuid        primary key default gen_random_uuid(),
    ameaca_id             uuid        not null references ameaca (id),
    autor_id              uuid        not null references usuario (id),
    versao_metodologia_id uuid        not null references versao_metodologia (id),
    origem                varchar(20) not null,
    -- Códigos de opcao_metodologia da mesma versão (validados pela aplicação).
    contencao             varchar(40),
    comportamento         varchar(40),
    estado_ameaca         varchar(40),
    recursos_disponiveis  text,
    resumo                text,
    incertezas            text,
    criado_em             timestamptz not null,

    -- Alvo das FKs compostas de classificações e pontuações.
    constraint avaliacao_metodologia_id_uk unique (versao_metodologia_id, id),
    constraint avaliacao_origem_ck check (origem in ('MANUAL', 'ASSISTIDA_IA'))
);

-- Avaliação atual = a mais recente (ordenação determinística por criado_em, id).
create index avaliacao_ameaca_criado_ix on avaliacao (ameaca_id, criado_em desc, id desc);

-- As FKs compostas garantem que nível e atributo pertencem à versão de metodologia da avaliação.
create table avaliacao_classificacao (
    avaliacao_id          uuid        not null,
    versao_metodologia_id uuid        not null,
    tipo                  varchar(20) not null,
    -- null = classificação desconhecida.
    nivel_ameaca_id       uuid,
    justificativa         text,

    primary key (avaliacao_id, tipo),
    constraint avaliacao_classificacao_avaliacao_fk foreign key (versao_metodologia_id, avaliacao_id)
        references avaliacao (versao_metodologia_id, id) on delete cascade,
    constraint avaliacao_classificacao_nivel_fk foreign key (versao_metodologia_id, nivel_ameaca_id)
        references nivel_ameaca (versao_metodologia_id, id),
    constraint avaliacao_classificacao_tipo_ck check (tipo in ('ABSOLUTA', 'RELATIVA', 'POTENCIAL'))
);

create table avaliacao_pontuacao (
    avaliacao_id          uuid     not null,
    versao_metodologia_id uuid     not null,
    atributo_id           uuid     not null,
    -- null = indeterminado (nunca tratado como zero). Faixa validada pela aplicação.
    nota                  smallint,
    justificativa         text,

    primary key (avaliacao_id, atributo_id),
    constraint avaliacao_pontuacao_avaliacao_fk foreign key (versao_metodologia_id, avaliacao_id)
        references avaliacao (versao_metodologia_id, id) on delete cascade,
    constraint avaliacao_pontuacao_atributo_fk foreign key (versao_metodologia_id, atributo_id)
        references atributo (versao_metodologia_id, id)
);
