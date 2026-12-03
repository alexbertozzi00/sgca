package com.sgca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Migrations aplicadas em banco vazio + invariantes do catálogo v0.1. */
@IntegrationTest
class MigracoesIntegrationTest {

    @Autowired
    Flyway flyway;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void todasAsMigrationsForamAplicadas() {
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied())
                .extracting(m -> m.getVersion().getVersion())
                .containsExactly("1", "2", "3");
    }

    @Test
    void metodologiaV01EhAUnicaVersaoAtiva() {
        assertThat(jdbc.queryForList("""
                        select m.code || ' ' || mv.version from methodology_version mv
                        join methodology m on m.id = mv.methodology_id where mv.status = 'ATIVA'""", String.class)).containsExactly("SGCA 0.1");
    }

    @Test
    void seedTemDezNiveisNaOrdemCanonica() {
        List<String> codigos = jdbc.queryForList("""
                select tl.code from threat_level tl
                join methodology_version mv on mv.id = tl.methodology_version_id
                where mv.version = '0.1' order by tl.ordinal""", String.class);
        assertThat(codigos)
                .containsExactly(
                        "RAT", "WOLF", "TIGER", "CHIMERA", "DEMON", "HYDRA", "DRAGON", "TITAN", "LEVIATHAN", "GOD");
        assertThat(jdbc.queryForList("select ordinal from threat_level order by ordinal", Integer.class))
                .containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
    }

    @Test
    void seedTemOitoAtributosComNotasDeZeroADez() {
        List<String> codigos = jdbc.queryForList(
                "select code from attribute_definition where min_score = 0 and max_score = 10 order by display_order",
                String.class);
        assertThat(codigos)
                .containsExactly(
                        "IMPACT",
                        "SCOPE",
                        "COMPLEXITY",
                        "URGENCY",
                        "ESCALATION",
                        "UNPREDICTABILITY",
                        "IRREVERSIBILITY",
                        "RESISTANCE");
    }

    @Test
    void rejeitaSegundaVersaoAtivaNaMesmaMetodologia() {
        assertThatThrownBy(() -> jdbc.update("""
                        insert into methodology_version (methodology_id, version, status, specification_ref)
                        select id, '9.9', 'ATIVA', 'x' from methodology where code = 'SGCA'""")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void permiteVersoesAtivasEmMetodologiasDiferentes() {
        jdbc.update("insert into methodology (code, name, description) values ('OUTRA', 'Outra', 'x')");
        int inseridas = jdbc.update("""
                insert into methodology_version (methodology_id, version, status, specification_ref)
                select id, '1.0', 'ATIVA', 'x' from methodology where code = 'OUTRA'""");
        assertThat(inseridas).isEqualTo(1);
    }

    @Test
    void rejeitaCorDeNivelInvalida() {
        assertThatThrownBy(() -> jdbc.update("""
                        insert into threat_level (methodology_version_id, code, ordinal, name, description, color)
                        select id, 'INVALID', 99, 'x', 'x', 'red' from methodology_version where version = '0.1'""")).isInstanceOf(DataIntegrityViolationException.class);
    }
}
