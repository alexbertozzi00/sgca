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

/** Migrations aplicadas em banco vazio + invariantes do catálogo (SGCA v0.1 e v0.2). */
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
                .containsExactly("1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
    }

    @Test
    void metodologiaV02EhAUnicaVersaoAtivaEAV01FicaDescontinuada() {
        assertThat(jdbc.queryForList("""
                        select m.codigo || ' ' || vm.versao || ' ' || vm.status from versao_metodologia vm
                        join metodologia m on m.id = vm.metodologia_id where m.codigo = 'SGCA' order by vm.versao""", String.class)).containsExactly("SGCA 0.1 DESCONTINUADA", "SGCA 0.2 ATIVA");
    }

    @Test
    void seedTemDezNiveisNaOrdemCanonicaEmCadaVersao() {
        for (String versao : List.of("0.1", "0.2")) {
            assertThat(jdbc.queryForList("""
                            select n.codigo from nivel_ameaca n
                            join versao_metodologia vm on vm.id = n.versao_metodologia_id
                            where vm.versao = ? order by n.ordem""", String.class, versao))
                    .containsExactly(
                            "RAT", "WOLF", "TIGER", "CHIMERA", "DEMON", "HYDRA", "DRAGON", "TITAN", "LEVIATHAN", "GOD");
            assertThat(jdbc.queryForList("""
                            select n.ordem from nivel_ameaca n
                            join versao_metodologia vm on vm.id = n.versao_metodologia_id
                            where vm.versao = ? order by n.ordem""", Integer.class, versao)).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        }
        assertThat(jdbc.queryForObject("""
                        select n.descricao from nivel_ameaca n
                        join versao_metodologia vm on vm.id = n.versao_metodologia_id
                        where vm.versao = '0.2' and n.codigo = 'DEMON'""", String.class))
                .isEqualTo("Uma função central. Recuperação: esforço extraordinário; algumas perdas ficam.");
    }

    @Test
    void seedTemOitoAtributosComNotasDeZeroADezNaOrdemDeCadaVersao() {
        String sql = """
                select a.codigo from atributo a
                join versao_metodologia vm on vm.id = a.versao_metodologia_id
                where vm.versao = ? and a.nota_minima = 0 and a.nota_maxima = 10 order by a.ordem_exibicao""";
        assertThat(jdbc.queryForList(sql, String.class, "0.1"))
                .containsExactly(
                        "IMPACT",
                        "SCOPE",
                        "COMPLEXITY",
                        "URGENCY",
                        "ESCALATION",
                        "UNPREDICTABILITY",
                        "IRREVERSIBILITY",
                        "RESISTANCE");
        // v0.2: dano, dificuldade, dinâmica.
        assertThat(jdbc.queryForList(sql, String.class, "0.2"))
                .containsExactly(
                        "IMPACT",
                        "SCOPE",
                        "IRREVERSIBILITY",
                        "COMPLEXITY",
                        "RESISTANCE",
                        "UNPREDICTABILITY",
                        "ESCALATION",
                        "URGENCY");
    }

    @Test
    void seedV02TemCincoAncorasPorAtributo() {
        assertThat(jdbc.queryForList("""
                        select a.codigo || ':' || string_agg(an.nota::text, ',' order by an.nota)
                        from ancora_atributo an
                        join atributo a on a.id = an.atributo_id
                        join versao_metodologia vm on vm.id = a.versao_metodologia_id
                        where vm.versao = '0.2' group by a.codigo, a.ordem_exibicao order by a.ordem_exibicao""", String.class))
                .containsExactly(
                        "IMPACT:0,3,5,7,10",
                        "SCOPE:0,3,5,7,10",
                        "IRREVERSIBILITY:0,3,5,7,10",
                        "COMPLEXITY:0,3,5,7,10",
                        "RESISTANCE:0,3,5,7,10",
                        "UNPREDICTABILITY:0,3,5,7,10",
                        "ESCALATION:0,3,5,7,10",
                        "URGENCY:0,3,5,7,10");
        // "—" na especificação = sem exemplo.
        assertThat(jdbc.queryForList("""
                        select a.codigo || ' ' || an.nota from ancora_atributo an
                        join atributo a on a.id = an.atributo_id
                        where an.exemplo is null order by a.ordem_exibicao, an.nota""", String.class))
                .containsExactly(
                        "IMPACT 0",
                        "SCOPE 0",
                        "IRREVERSIBILITY 0",
                        "COMPLEXITY 0",
                        "COMPLEXITY 10",
                        "UNPREDICTABILITY 0");
        assertThat(jdbc.queryForObject("""
                        select count(*) from ancora_atributo an
                        join atributo a on a.id = an.atributo_id
                        join versao_metodologia vm on vm.id = a.versao_metodologia_id
                        where vm.versao = '0.1'""", Integer.class)).isZero();
    }

    @Test
    void seedV02TemNaturezaEProbabilidade() {
        String sql = """
                select o.codigo from opcao_metodologia o
                join versao_metodologia vm on vm.id = o.versao_metodologia_id
                where vm.versao = ? and o.categoria = ? order by o.ordem_exibicao""";
        assertThat(jdbc.queryForList(sql, String.class, "0.2", "NATUREZA")).containsExactly("RISK", "INCIDENT");
        assertThat(jdbc.queryForList(sql, String.class, "0.2", "PROBABILIDADE"))
                .containsExactly("RARE", "UNLIKELY", "POSSIBLE", "LIKELY", "ALMOST_CERTAIN", "UNDETERMINED");
        assertThat(jdbc.queryForList(sql, String.class, "0.2", "ESTADO_AMEACA"))
                .containsExactly("ACTIVE", "IN_CONTAINMENT", "CONTAINED", "NEUTRALIZED");
        assertThat(jdbc.queryForList(sql, String.class, "0.1", "NATUREZA")).isEmpty();
    }

    @Test
    void rejeitaAncoraForaDasNotasAncoraERepetida() {
        String inserir = """
                insert into ancora_atributo (atributo_id, nota, descricao)
                select a.id, ?, 'x' from atributo a
                join versao_metodologia vm on vm.id = a.versao_metodologia_id
                where vm.versao = '0.2' and a.codigo = 'IMPACT'""";
        assertThatThrownBy(() -> jdbc.update(inserir, 4)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(inserir, 5)).isInstanceOf(DataIntegrityViolationException.class);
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

        // Os níveis DRAGON pertencem às versões da SGCA, não à versão da avaliação.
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
