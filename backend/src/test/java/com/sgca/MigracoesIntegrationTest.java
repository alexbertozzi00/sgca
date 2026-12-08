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
                .containsExactly("1", "2", "3", "4", "5", "6", "7");
    }

    @Test
    void metodologiaV01EhAUnicaVersaoAtiva() {
        assertThat(jdbc.queryForList("""
                        select m.codigo || ' ' || vm.versao from versao_metodologia vm
                        join metodologia m on m.id = vm.metodologia_id where vm.status = 'ATIVA'""", String.class)).containsExactly("SGCA 0.1");
    }

    @Test
    void seedTemDezNiveisNaOrdemCanonica() {
        List<String> codigos = jdbc.queryForList("""
                select n.codigo from nivel_ameaca n
                join versao_metodologia vm on vm.id = n.versao_metodologia_id
                where vm.versao = '0.1' order by n.ordem""", String.class);
        assertThat(codigos)
                .containsExactly(
                        "RAT", "WOLF", "TIGER", "CHIMERA", "DEMON", "HYDRA", "DRAGON", "TITAN", "LEVIATHAN", "GOD");
        assertThat(jdbc.queryForList("select ordem from nivel_ameaca order by ordem", Integer.class))
                .containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
    }

    @Test
    void seedTemOitoAtributosComNotasDeZeroADez() {
        List<String> codigos = jdbc.queryForList(
                "select codigo from atributo where nota_minima = 0 and nota_maxima = 10 order by ordem_exibicao",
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
                        insert into versao_metodologia (metodologia_id, versao, status, referencia_especificacao)
                        select id, '9.9', 'ATIVA', 'x' from metodologia where codigo = 'SGCA'""")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void permiteVersoesAtivasEmMetodologiasDiferentes() {
        jdbc.update("insert into metodologia (codigo, nome, descricao) values ('OUTRA', 'Outra', 'x')");
        int inseridas = jdbc.update("""
                insert into versao_metodologia (metodologia_id, versao, status, referencia_especificacao)
                select id, '1.0', 'ATIVA', 'x' from metodologia where codigo = 'OUTRA'""");
        assertThat(inseridas).isEqualTo(1);
    }

    @Test
    void rejeitaCorDeNivelInvalida() {
        assertThatThrownBy(() -> jdbc.update("""
                        insert into nivel_ameaca (versao_metodologia_id, codigo, ordem, nome, descricao, cor)
                        select id, 'INVALID', 99, 'x', 'x', 'red' from versao_metodologia where versao = '0.1'""")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void rejeitaNivelDeOutraVersaoDeMetodologiaNaClassificacao() {
        jdbc.update("insert into metodologia (codigo, nome, descricao) values ('OUTRA_FK', 'Outra', 'x')");
        jdbc.update("""
                insert into versao_metodologia (metodologia_id, versao, status, referencia_especificacao)
                select id, '1.0', 'ATIVA', 'x' from metodologia where codigo = 'OUTRA_FK'""");
        jdbc.update("""
                insert into ameaca (proprietario_id, titulo, descricao, sistema_referencia, criado_em, atualizado_em)
                select id, 'Teste FK', 'x', 'x', now(), now() from usuario limit 1""");
        jdbc.update("""
                insert into avaliacao (ameaca_id, autor_id, versao_metodologia_id, origem, criado_em)
                select a.id, a.proprietario_id, vm.id, 'MANUAL', now()
                from ameaca a, versao_metodologia vm join metodologia m on m.id = vm.metodologia_id
                where a.titulo = 'Teste FK' and m.codigo = 'OUTRA_FK'""");

        // Nível DRAGON pertence à SGCA 0.1, não à versão da avaliação.
        assertThatThrownBy(() -> jdbc.update("""
                        insert into avaliacao_classificacao (avaliacao_id, versao_metodologia_id, tipo, nivel_ameaca_id)
                        select av.id, av.versao_metodologia_id, 'ABSOLUTA', n.id
                        from avaliacao av, nivel_ameaca n
                        where av.ameaca_id = (select id from ameaca where titulo = 'Teste FK') and n.codigo = 'DRAGON'""")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void aceitaOrigemAgenteIaERejeitaOrigemDesconhecida() {
        jdbc.update("""
                insert into ameaca (proprietario_id, titulo, descricao, sistema_referencia, criado_em, atualizado_em)
                select id, 'Teste origem', 'x', 'x', now(), now() from usuario limit 1""");
        String inserirAvaliacao = """
                insert into avaliacao (ameaca_id, autor_id, versao_metodologia_id, origem, criado_em)
                select a.id, a.proprietario_id, vm.id, ?, now()
                from ameaca a, versao_metodologia vm
                where a.titulo = 'Teste origem' and vm.versao = '0.1'""";

        assertThat(jdbc.update(inserirAvaliacao, "AGENTE_IA")).isEqualTo(1);
        assertThatThrownBy(() -> jdbc.update(inserirAvaliacao, "ROBO"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
