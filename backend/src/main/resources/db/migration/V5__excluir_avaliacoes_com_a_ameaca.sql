-- Exclusão definitiva de ameaça (permitida apenas para ameaças arquivadas): as avaliações vão junto.
-- Classificações e pontuações já são removidas em cascata a partir da avaliação.

alter table avaliacao
    drop constraint avaliacao_ameaca_id_fkey,
    add constraint avaliacao_ameaca_fk foreign key (ameaca_id) references ameaca (id) on delete cascade;
