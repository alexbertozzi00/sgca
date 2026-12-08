-- Natureza (risco ou incidente) e probabilidade da avaliação, a partir da SGCA v0.2.
-- Como contenção, comportamento e estado: códigos de opcao_metodologia da mesma versão, validados pela aplicação
-- (natureza obrigatória quando a versão a define; probabilidade só para riscos).
-- Avaliações em versões sem essas categorias (SGCA v0.1) ficam com ambas nulas.
alter table avaliacao
    add column natureza      varchar(40),
    add column probabilidade varchar(40);
