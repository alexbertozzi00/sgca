package com.sgca.controller;

import static com.sgca.CsrfDeTeste.csrfSpa;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sgca.IntegrationTest;
import com.sgca.model.entity.Usuario;
import com.sgca.repository.UsuarioRepository;
import com.sgca.security.UsuarioDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class AmeacaControllerIntegrationTest {

    static final String OUTRO_OPERADOR = "outro.ameacas";

    static final String AMEACA_COMPLETA = """
            {
              "titulo": "  Instabilidade em serviço crítico  ",
              "descricao": "Falhas recorrentes em uma integração externa.",
              "sistemaReferencia": "Operação de um sistema web",
              "dominios": ["OPERATIONAL", "TECHNOLOGY"],
              "avaliacao": {
                "metodologia": "SGCA",
                "classificacoes": [
                  {"tipo": "ABSOLUTA", "nivel": "DRAGON", "justificativa": "Interrupção sistêmica possível."},
                  {"tipo": "POTENCIAL", "nivel": "TITAN", "justificativa": "Falha em cadeia."}
                ],
                "pontuacoes": [
                  {"atributo": "IMPACT", "nota": 9, "justificativa": "Afeta a operação principal."},
                  {"atributo": "SCOPE", "nota": 0},
                  {"atributo": "IRREVERSIBILITY", "nota": null, "justificativa": "Sem informação."}
                ],
                "contencao": "DIFFICULT",
                "comportamento": "PROGRESSIVE",
                "estadoAmeaca": "ACTIVE",
                "recursosDisponiveis": "Equipe de dois desenvolvedores.",
                "resumo": "Investigar a dependência.",
                "incertezas": "   "
              }
            }""";

    @Autowired
    MockMvc mvc;

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    UsuarioDetailsService usuarioDetailsService;

    @Autowired
    JdbcTemplate jdbc;

    UserDetails operador;
    UserDetails outroOperador;

    @BeforeEach
    void carregarOperadores() {
        if (!usuarioRepository.existsByLogin(OUTRO_OPERADOR)) {
            usuarioRepository.save(new Usuario(OUTRO_OPERADOR, passwordEncoder.encode("senha-forte-do-outro"), null));
        }
        operador = usuarioDetailsService.loadUserByUsername(IntegrationTest.OPERADOR);
        outroOperador = usuarioDetailsService.loadUserByUsername(OUTRO_OPERADOR);
    }

    @Test
    void criaAmeacaComPrimeiraAvaliacaoERecuperaDossie() throws Exception {
        String corpo = criar(operador, AMEACA_COMPLETA)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/threats/")))
                .andExpect(jsonPath("$.titulo").value("Instabilidade em serviço crítico"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(corpo, "$.id");

        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Instabilidade em serviço crítico"))
                .andExpect(jsonPath("$.sistemaReferencia").value("Operação de um sistema web"))
                // Domínios na ordem do catálogo, não na ordem enviada.
                .andExpect(jsonPath("$.dominios").value(contains("TECHNOLOGY", "OPERATIONAL")))
                .andExpect(jsonPath("$.criadoEm").isNotEmpty())
                .andExpect(jsonPath("$.avaliacaoAtual.metodologia").value("SGCA"))
                .andExpect(jsonPath("$.avaliacaoAtual.versaoMetodologia").value("0.1"))
                .andExpect(jsonPath("$.avaliacaoAtual.origem").value("MANUAL"))
                // As três classificações sempre presentes; a relativa omitida fica desconhecida.
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[*].tipo")
                        .value(contains("ABSOLUTA", "RELATIVA", "POTENCIAL")))
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[0].nivel").value("DRAGON"))
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[1].nivel").value(nullValue()))
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[2].nivel").value("TITAN"))
                // Todos os atributos na ordem canônica; nota zero é diferente de indeterminada.
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[*].atributo")
                        .value(contains(
                                "IMPACT",
                                "SCOPE",
                                "COMPLEXITY",
                                "URGENCY",
                                "ESCALATION",
                                "UNPREDICTABILITY",
                                "IRREVERSIBILITY",
                                "RESISTANCE")))
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[0].nota").value(9))
                .andExpect(
                        jsonPath("$.avaliacaoAtual.pontuacoes[0].justificativa").value("Afeta a operação principal."))
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[1].nota").value(0))
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[2].nota").value(nullValue()))
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[6].nota").value(nullValue()))
                .andExpect(
                        jsonPath("$.avaliacaoAtual.pontuacoes[6].justificativa").value("Sem informação."))
                .andExpect(jsonPath("$.avaliacaoAtual.contencao").value("DIFFICULT"))
                .andExpect(jsonPath("$.avaliacaoAtual.comportamento").value("PROGRESSIVE"))
                .andExpect(jsonPath("$.avaliacaoAtual.estadoAmeaca").value("ACTIVE"))
                .andExpect(jsonPath("$.avaliacaoAtual.recursosDisponiveis").value("Equipe de dois desenvolvedores."))
                .andExpect(jsonPath("$.avaliacaoAtual.incertezas").value(nullValue()));

        mvc.perform(get("/api/v1/threats").with(user(operador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(hasItem(id)));
    }

    @Test
    void outroOperadorNaoAcessaNemListaAAmeaca() throws Exception {
        String id = JsonPath.read(
                criar(operador, AMEACA_COMPLETA).andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/v1/threats/{id}", id).with(user(outroOperador)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Ameaça não encontrada."));
        mvc.perform(get("/api/v1/threats").with(user(outroOperador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(not(hasItem(id))));
    }

    @Test
    void exigeAutenticacaoECsrf() throws Exception {
        mvc.perform(get("/api/v1/threats")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/threats")
                        .with(user(operador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(AMEACA_COMPLETA))
                .andExpect(status().isForbidden());
    }

    @Test
    void ameacaInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/v1/threats/{id}", "00000000-0000-0000-0000-000000000000")
                        .with(user(operador)))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejeitaCamposObrigatoriosAusentes() throws Exception {
        criar(operador, """
                        {"titulo": " ", "descricao": "x", "sistemaReferencia": "x", "avaliacao": {"metodologia": "SGCA"}}""").andExpect(status().isBadRequest());
        criar(operador, """
                        {"titulo": "x", "descricao": "x", "sistemaReferencia": "x"}""").andExpect(status().isBadRequest());
        criar(operador, """
                        {"titulo": "x", "descricao": "x", "avaliacao": {"metodologia": "SGCA"}}""").andExpect(status().isBadRequest());
        criar(operador, """
                        {"titulo": "x", "descricao": "x", "sistemaReferencia": "   ", "avaliacao": {"metodologia": "SGCA"}}""").andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaCodigosDesconhecidosENotasForaDaFaixa() throws Exception {
        esperarErro(avaliacao("\"metodologia\": \"NAO_EXISTE\""), "Metodologia desconhecida: NAO_EXISTE");
        esperarErro(
                avaliacao(
                        "\"metodologia\": \"SGCA\", \"classificacoes\": [{\"tipo\": \"ABSOLUTA\", \"nivel\": \"KAIJU\"}]"),
                "Nível de ameaça desconhecido: KAIJU");
        esperarErro(
                avaliacao("\"metodologia\": \"SGCA\", \"classificacoes\": "
                        + "[{\"tipo\": \"ABSOLUTA\"}, {\"tipo\": \"ABSOLUTA\", \"nivel\": \"RAT\"}]"),
                "Classificação repetida: ABSOLUTA");
        esperarErro(
                avaliacao("\"metodologia\": \"SGCA\", \"pontuacoes\": [{\"atributo\": \"IMPACT\", \"nota\": 11}]"),
                "Nota de Impacto fora da faixa (0 a 10).");
        esperarErro(
                avaliacao("\"metodologia\": \"SGCA\", \"pontuacoes\": [{\"atributo\": \"IMPACT\", \"nota\": -1}]"),
                "Nota de Impacto fora da faixa (0 a 10).");
        esperarErro(
                avaliacao("\"metodologia\": \"SGCA\", \"pontuacoes\": [{\"atributo\": \"LUCK\", \"nota\": 1}]"),
                "Atributo desconhecido: LUCK");
        esperarErro(
                avaliacao("\"metodologia\": \"SGCA\", \"contencao\": \"ACTIVE\""),
                "Opção de contenção desconhecida: ACTIVE");
        esperarErro("""
                        {"titulo": "x", "descricao": "x", "sistemaReferencia": "x", "dominios": ["TECHNOLOGY", "MAGIC"],
                         "avaliacao": {"metodologia": "SGCA"}}""", "Domínio desconhecido: MAGIC");
    }

    @Test
    void avaliacaoInvalidaNaoDeixaAmeacaOrfa() throws Exception {
        criar(operador, """
                        {"titulo": "Ameaça atômica", "descricao": "x", "sistemaReferencia": "x",
                         "avaliacao": {"metodologia": "SGCA", "pontuacoes": [{"atributo": "IMPACT", "nota": 99}]}}""").andExpect(status().isBadRequest());
        Integer ameacas =
                jdbc.queryForObject("select count(*) from ameaca where titulo = 'Ameaça atômica'", Integer.class);
        assertThat(ameacas).isZero();
    }

    @Test
    void aceitaAvaliacaoSemNenhumaClassificacaoOuNota() throws Exception {
        criar(operador, avaliacao("\"metodologia\": \"SGCA\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dominios").isEmpty())
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[0].nivel").value(nullValue()))
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[0].nota").value(nullValue()));
    }

    @Test
    void editaIdentificacaoSemAlterarAAvaliacao() throws Exception {
        String id = criarId(operador);

        editar(operador, id, """
                        {"titulo": "  Novo título ", "descricao": "Nova descrição.", "sistemaReferencia": " Time de dados  ",
                         "dominios": ["FINANCIAL"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Novo título"))
                .andExpect(jsonPath("$.sistemaReferencia").value("Time de dados"))
                .andExpect(jsonPath("$.dominios").value(contains("FINANCIAL")));

        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador)))
                .andExpect(jsonPath("$.descricao").value("Nova descrição."))
                .andExpect(jsonPath("$.dominios").value(contains("FINANCIAL")))
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[0].nivel").value("DRAGON"));
    }

    @Test
    void edicaoValidaCamposEDominios() throws Exception {
        String id = criarId(operador);

        editar(operador, id, """
                        {"titulo": " ", "descricao": "x", "sistemaReferencia": "x"}""").andExpect(status().isBadRequest());
        editar(operador, id, """
                        {"titulo": "x", "descricao": "x", "sistemaReferencia": "   "}""").andExpect(status().isBadRequest());
        editar(operador, id, """
                        {"titulo": "x", "descricao": "x"}""").andExpect(status().isBadRequest());
        editar(operador, id, """
                        {"titulo": "x", "descricao": "x", "sistemaReferencia": "x", "dominios": ["MAGIC"]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Domínio desconhecido: MAGIC"));
    }

    @Test
    void reavaliacaoViraAAvaliacaoAtualSemApagarAAnterior() throws Exception {
        String id = criarId(operador);

        reavaliar(operador, id, """
                        {"metodologia": "SGCA",
                         "classificacoes": [{"tipo": "ABSOLUTA", "nivel": "TITAN"}],
                         "pontuacoes": [{"atributo": "IMPACT", "nota": 10}]}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classificacoes[0].nivel").value("TITAN"));

        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador)))
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[0].nivel").value("TITAN"))
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[0].nota").value(10));
        assertThat(contarAvaliacoes(id)).isEqualTo(2);
    }

    @Test
    void arquivaRestauraEListaSeparadamente() throws Exception {
        String id = criarId(operador);

        acao(operador, id, "archive")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arquivadoEm").isNotEmpty());
        mvc.perform(get("/api/v1/threats").with(user(operador)))
                .andExpect(jsonPath("$[*].id").value(not(hasItem(id))));
        mvc.perform(get("/api/v1/threats").param("arquivadas", "true").with(user(operador)))
                .andExpect(jsonPath("$[*].id").value(hasItem(id)))
                .andExpect(jsonPath("$[0].arquivadoEm").isNotEmpty());

        acao(operador, id, "restore")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arquivadoEm").value(nullValue()));
        mvc.perform(get("/api/v1/threats").with(user(operador)))
                .andExpect(jsonPath("$[*].id").value(hasItem(id)));
    }

    @Test
    void ameacaArquivadaNaoPodeSerEditadaNemReavaliada() throws Exception {
        String id = criarId(operador);
        acao(operador, id, "archive");

        editar(operador, id, """
                        {"titulo": "x", "descricao": "x", "sistemaReferencia": "x"}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ameaça arquivada: restaure-a antes de alterá-la."));
        reavaliar(operador, id, """
                        {"metodologia": "SGCA"}""").andExpect(status().isConflict());
    }

    @Test
    void exclusaoDefinitivaExigeArquivamentoERemoveAvaliacoes() throws Exception {
        String id = criarId(operador);

        excluir(operador, id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Arquive a ameaça antes de excluí-la definitivamente."));

        acao(operador, id, "archive");
        excluir(operador, id).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador))).andExpect(status().isNotFound());
        assertThat(contarAvaliacoes(id)).isZero();
    }

    @Test
    void outroOperadorNaoEditaReavaliaArquivaNemExclui() throws Exception {
        String id = criarId(operador);

        editar(outroOperador, id, """
                        {"titulo": "x", "descricao": "x", "sistemaReferencia": "x"}""").andExpect(status().isNotFound());
        reavaliar(outroOperador, id, """
                        {"metodologia": "SGCA"}""").andExpect(status().isNotFound());
        acao(outroOperador, id, "archive").andExpect(status().isNotFound());
        excluir(outroOperador, id).andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arquivadoEm").value(nullValue()));
        assertThat(contarAvaliacoes(id)).isEqualTo(1);
    }

    private String criarId(UserDetails usuario) throws Exception {
        return JsonPath.read(
                criar(usuario, AMEACA_COMPLETA).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private Integer contarAvaliacoes(String ameacaId) {
        return jdbc.queryForObject("select count(*) from avaliacao where ameaca_id = ?::uuid", Integer.class, ameacaId);
    }

    private ResultActions editar(UserDetails usuario, String id, String json) throws Exception {
        return mvc.perform(put("/api/v1/threats/{id}", id)
                .with(user(usuario))
                .with(csrfSpa())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions reavaliar(UserDetails usuario, String id, String json) throws Exception {
        return mvc.perform(post("/api/v1/threats/{id}/assessments", id)
                .with(user(usuario))
                .with(csrfSpa())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions acao(UserDetails usuario, String id, String acao) throws Exception {
        return mvc.perform(post("/api/v1/threats/{id}/{acao}", id, acao)
                .with(user(usuario))
                .with(csrfSpa()));
    }

    private ResultActions excluir(UserDetails usuario, String id) throws Exception {
        return mvc.perform(
                delete("/api/v1/threats/{id}", id).with(user(usuario)).with(csrfSpa()));
    }

    private ResultActions criar(UserDetails usuario, String json) throws Exception {
        return mvc.perform(post("/api/v1/threats")
                .with(user(usuario))
                .with(csrfSpa())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private void esperarErro(String json, String detalhe) throws Exception {
        criar(operador, json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(detalhe));
    }

    private static String avaliacao(String camposAvaliacao) {
        return "{\"titulo\": \"Teste\", \"descricao\": \"Descrição\", \"sistemaReferencia\": \"Produto X\", "
                + "\"avaliacao\": {" + camposAvaliacao + "}}";
    }
}
