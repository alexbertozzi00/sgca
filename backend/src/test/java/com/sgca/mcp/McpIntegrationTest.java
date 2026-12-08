package com.sgca.mcp;

import static com.sgca.CsrfDeTeste.csrfSpa;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sgca.IntegrationTest;
import com.sgca.model.entity.Usuario;
import com.sgca.repository.UsuarioRepository;
import com.sgca.security.UsuarioAutenticado;
import com.sgca.security.UsuarioDetailsService;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Servidor MCP pelo endpoint HTTP real ({@code POST /mcp}, Streamable HTTP sem estado), autenticado por token. */
@IntegrationTest
class McpIntegrationTest {

    static final String OUTRO_OPERADOR = "outro.mcp";

    static final Pattern ID = Pattern.compile("Id: (\\S+)");

    /** Argumentos válidos de registrar_ameaca; {@code %s} = título (para achar a ameaça no banco). */
    static final String AMEACA = """
            {"titulo": "%s",
             "descricao": "Certificado TLS do site expira em 10 dias e não há renovação automática.",
             "sistemaReferencia": "Loja virtual",
             "dominios": ["SECURITY", "TECHNOLOGY"],
             "avaliacao": {
               "natureza": "RISK",
               "probabilidade": "LIKELY",
               "classificacoes": [
                 {"tipo": "ABSOLUTA", "nivel": "WOLF", "justificativa": "Nada atingido ainda."},
                 {"tipo": "RELATIVA", "nivel": null, "justificativa": null},
                 {"tipo": "POTENCIAL", "nivel": "DRAGON", "justificativa": "Site inteiro fora do ar."}
               ],
               "pontuacoes": [
                 {"atributo": "IMPACT", "nota": 7, "justificativa": "Capacidade de vender."},
                 {"atributo": "URGENCY", "nota": 3, "justificativa": null},
                 {"atributo": "COMPLEXITY", "nota": null, "justificativa": "Sem informação."}
               ],
               "contencao": "EASY",
               "comportamento": "STABLE",
               "estadoAmeaca": "ACTIVE",
               "resumo": "Risco de indisponibilidade total."
             }}""";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    UsuarioDetailsService usuarioDetailsService;

    @Autowired
    FerramentaRegistrarAmeaca ferramentaRegistrarAmeaca;

    UserDetails operador;
    UserDetails outroOperador;

    @BeforeEach
    void carregarOperadores() {
        if (!usuarioRepository.existsByLogin(OUTRO_OPERADOR)) {
            usuarioRepository.save(new Usuario(OUTRO_OPERADOR, passwordEncoder.encode("senha-forte-do-mcp"), null));
        }
        operador = usuarioDetailsService.loadUserByUsername(IntegrationTest.OPERADOR);
        outroOperador = usuarioDetailsService.loadUserByUsername(OUTRO_OPERADOR);
    }

    @Test
    void inicializaEListaAsFerramentasComSchemaGeradoDaVersaoVigente() throws Exception {
        String token = criarToken(operador);

        mcp(token, """
                        {"jsonrpc": "2.0", "id": 1, "method": "initialize",
                         "params": {"protocolVersion": "2025-06-18", "capabilities": {},
                                    "clientInfo": {"name": "teste", "version": "1.0"}}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.serverInfo.name").value("sgca"))
                .andExpect(jsonPath("$.result.protocolVersion").value("2025-06-18"))
                .andExpect(jsonPath("$.result.capabilities.tools").exists())
                .andExpect(jsonPath("$.result.instructions").value(containsString("obter_metodologia")));
        mcp(token, """
                        {"jsonrpc": "2.0", "method": "notifications/initialized"}""").andExpect(status().isAccepted());

        String lista = mcp(token, """
                        {"jsonrpc": "2.0", "id": 2, "method": "tools/list"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tools[*].name").value(hasItems("obter_metodologia", "registrar_ameaca")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String schema = "$.result.tools[?(@.name == 'registrar_ameaca')].inputSchema";
        assertThat(JsonPath.<List<List<String>>>read(lista, schema + ".required"))
                .containsExactly(List.of("titulo", "descricao", "sistemaReferencia", "avaliacao"));
        assertThat(JsonPath.<List<List<String>>>read(lista, schema + ".properties.avaliacao.required"))
                .containsExactly(List.of("natureza"));
        assertThat(
                        JsonPath.<List<List<String>>>read(
                                lista,
                                schema
                                        + ".properties.avaliacao.properties.classificacoes.items.properties.nivel.anyOf[0].enum"))
                .containsExactly(List.of(
                        "RAT", "WOLF", "TIGER", "CHIMERA", "DEMON", "HYDRA", "DRAGON", "TITAN", "LEVIATHAN", "GOD"));
        assertThat(JsonPath.<List<List<String>>>read(
                        lista, schema + ".properties.avaliacao.properties.classificacoes.items.properties.tipo.enum"))
                .containsExactly(List.of("ABSOLUTA", "RELATIVA", "POTENCIAL"));
        assertThat(JsonPath.<List<List<String>>>read(
                        lista, schema + ".properties.avaliacao.properties.pontuacoes.items.properties.atributo.enum"))
                .containsExactly(List.of(
                        "IMPACT",
                        "SCOPE",
                        "IRREVERSIBILITY",
                        "COMPLEXITY",
                        "RESISTANCE",
                        "UNPREDICTABILITY",
                        "ESCALATION",
                        "URGENCY"));
        assertThat(JsonPath.<List<List<Integer>>>read(
                        lista,
                        schema + ".properties.avaliacao.properties.pontuacoes.items.properties.nota.anyOf[0].enum"))
                .containsExactly(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10));
        assertThat(JsonPath.<List<List<String>>>read(lista, schema + ".properties.avaliacao.properties.natureza.enum"))
                .containsExactly(List.of("RISK", "INCIDENT"));
        assertThat(JsonPath.<List<List<String>>>read(
                        lista, schema + ".properties.avaliacao.properties.probabilidade.anyOf[0].enum"))
                .containsExactly(List.of("RARE", "UNLIKELY", "POSSIBLE", "LIKELY", "ALMOST_CERTAIN", "UNDETERMINED"));
        assertThat(JsonPath.<List<List<String>>>read(
                        lista, schema + ".properties.avaliacao.properties.contencao.anyOf[0].enum"))
                .containsExactly(List.of("EASY", "MODERATE", "DIFFICULT", "EXTREME", "UNDETERMINED"));
        assertThat(JsonPath.<List<List<String>>>read(lista, schema + ".properties.dominios.items.enum"))
                .containsExactly(List.of(
                        "TECHNOLOGY",
                        "OPERATIONAL",
                        "FINANCIAL",
                        "PROFESSIONAL",
                        "PERSONAL",
                        "REPUTATIONAL",
                        "SECURITY",
                        "SOCIAL"));
        assertThat(JsonPath.<List<String>>read(lista, "$.result.tools[?(@.name == 'registrar_ameaca')].description"))
                .singleElement()
                .asString()
                .contains("obter_metodologia", "duplicata", "confirmar");
    }

    @Test
    void obterMetodologiaTrazCatalogoEEspecificacao() throws Exception {
        String resposta = chamar(criarToken(operador), "obter_metodologia", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String catalogo = JsonPath.read(resposta, "$.result.content[0].text");
        String especificacao = JsonPath.read(resposta, "$.result.content[1].text");
        String json = catalogo.substring(catalogo.indexOf('{'));
        assertThat(JsonPath.<String>read(json, "$.versao")).isEqualTo("0.2");
        assertThat(JsonPath.<String>read(json, "$.niveisAmeaca[6].codigo")).isEqualTo("DRAGON");
        assertThat(JsonPath.<List<Integer>>read(json, "$.atributos[0].ancoras[*].nota"))
                .containsExactly(0, 3, 5, 7, 10);
        assertThat(JsonPath.<List<String>>read(json, "$.natureza[*].codigo")).containsExactly("RISK", "INCIDENT");
        assertThat(especificacao)
                .startsWith("# Metodologia SGCA — v0.2")
                .contains("### 3.5. Calibração da classe absoluta", "## 6. Natureza e probabilidade");
    }

    @Test
    void registrarAmeacaGravaComoAgenteIaEmNomeDoDonoDoToken() throws Exception {
        String titulo = "Certificado TLS " + UUID.randomUUID();
        String tokenCriado = criarTokenResposta(operador, "Claude Code");
        String resposta = chamar(JsonPath.read(tokenCriado, "$.token"), "registrar_ameaca", AMEACA.formatted(titulo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String texto = JsonPath.read(resposta, "$.result.content[0].text");
        String id = extrairId(texto);

        assertThat(texto)
                .contains("origem AGENTE_IA")
                .contains("Título: " + titulo)
                .contains("Natureza: RISK (Risco)")
                .contains("Probabilidade: LIKELY (Provável)")
                .contains("Classificação absoluta: WOLF (Lobo, 2/10)")
                .contains("Classificação relativa: desconhecida")
                .contains("Classificação potencial: DRAGON (Dragão, 7/10)")
                .contains("Dossiê: http://localhost:5173/ameacas/" + id);

        UUID idOperador = ((UsuarioAutenticado) operador).getId();
        assertThat(jdbc.queryForObject("select proprietario_id from ameaca where id = ?::uuid", UUID.class, id))
                .isEqualTo(idOperador);
        assertThat(jdbc.queryForMap(
                        "select origem, autor_id, token_acesso_id from avaliacao where ameaca_id = ?::uuid", id))
                .containsEntry("origem", "AGENTE_IA")
                .containsEntry("autor_id", idOperador)
                .containsEntry("token_acesso_id", UUID.fromString(JsonPath.read(tokenCriado, "$.id")));

        // O dossiê pela API REST mostra a mesma avaliação, com o token usado; para outro operador a ameaça não existe.
        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sistemaReferencia").value("Loja virtual"))
                .andExpect(jsonPath("$.avaliacaoAtual.origem").value("AGENTE_IA"))
                .andExpect(jsonPath("$.avaliacaoAtual.tokenAcessoNome").value("Claude Code"))
                .andExpect(jsonPath("$.avaliacaoAtual.classificacoes[2].nivel").value("DRAGON"))
                .andExpect(jsonPath("$.avaliacaoAtual.pontuacoes[0].nota").value(7));
        mvc.perform(get("/api/v1/threats/{id}", id).with(user(outroOperador))).andExpect(status().isNotFound());
        assertThat(mvc.perform(get("/api/v1/threats").with(user(outroOperador)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .doesNotContain(id);
    }

    @Test
    void centralMostraAOrigemDaAvaliacaoMaisRecente() throws Exception {
        String id = registrar(criarToken(operador), "Origem na central " + UUID.randomUUID());
        String origem = "$[?(@.id == '%s')].origemUltimaAvaliacao".formatted(id);

        mvc.perform(get("/api/v1/threats").with(user(operador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(origem).value(contains("AGENTE_IA")));

        // Reavaliada pela interface, a avaliação atual passa a ser manual e sem token.
        mvc.perform(post("/api/v1/threats/{id}/assessments", id)
                        .with(user(operador))
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"metodologia": "SGCA", "natureza": "INCIDENT"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.origem").value("MANUAL"))
                .andExpect(jsonPath("$.tokenAcessoNome").value(nullValue()));
        mvc.perform(get("/api/v1/threats").with(user(operador)))
                .andExpect(jsonPath(origem).value(contains("MANUAL")));
    }

    @Test
    void revogarOTokenMantemAAvaliacaoSemONome() throws Exception {
        String tokenCriado = criarTokenResposta(operador, "Revogado depois");
        String tokenId = JsonPath.read(tokenCriado, "$.id");
        String id = registrar(JsonPath.read(tokenCriado, "$.token"), "Token revogado " + UUID.randomUUID());

        mvc.perform(delete("/api/v1/access-tokens/{id}", tokenId)
                        .with(user(operador))
                        .with(csrfSpa()))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForMap("select origem, token_acesso_id from avaliacao where ameaca_id = ?::uuid", id))
                .containsEntry("origem", "AGENTE_IA")
                .containsEntry("token_acesso_id", null);
        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avaliacaoAtual.origem").value("AGENTE_IA"))
                .andExpect(jsonPath("$.avaliacaoAtual.tokenAcessoNome").value(nullValue()));
    }

    @Test
    void ameacaRegistradaPeloTokenDeOutroOperadorFicaComEle() throws Exception {
        String titulo = "Do outro " + UUID.randomUUID();
        String texto = JsonPath.read(
                chamar(criarToken(outroOperador), "registrar_ameaca", AMEACA.formatted(titulo))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.result.content[0].text");
        String id = extrairId(texto);

        mvc.perform(get("/api/v1/threats/{id}", id).with(user(outroOperador))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/threats/{id}", id).with(user(operador))).andExpect(status().isNotFound());
    }

    @Test
    void errosDeValidacaoVoltamComoErroDaFerramentaComOsValoresAceitos() throws Exception {
        String token = criarToken(operador);
        String titulo = "Inválida " + UUID.randomUUID();
        String valida = AMEACA.formatted(titulo);

        esperarErro(
                token,
                valida.replace("\"natureza\": \"RISK\",", ""),
                "Natureza obrigatória nesta versão da" + " metodologia. Aceitas: RISK, INCIDENT.");
        esperarErro(
                token,
                valida.replace("\"probabilidade\": \"LIKELY\",", ""),
                "Probabilidade obrigatória quando a natureza é RISK (use UNDETERMINED se não for possível estimar)."
                        + " Aceitas: RARE, UNLIKELY, POSSIBLE, LIKELY, ALMOST_CERTAIN, UNDETERMINED.");
        esperarErro(
                token,
                valida.replace("\"natureza\": \"RISK\"", "\"natureza\": \"INCIDENT\""),
                "Probabilidade só se aplica a riscos: deixe-a vazia quando a natureza é INCIDENT (recebido: LIKELY).");
        esperarErro(
                token,
                valida.replace("\"nivel\": \"WOLF\"", "\"nivel\": \"KAIJU\""),
                "Nível de ameaça desconhecido: KAIJU. Aceitos: RAT, WOLF, TIGER, CHIMERA, DEMON, HYDRA, DRAGON, TITAN,"
                        + " LEVIATHAN, GOD.");
        esperarErro(
                token,
                valida.replace("\"tipo\": \"ABSOLUTA\"", "\"tipo\": \"ABSOLUTE\""),
                "avaliacao.classificacoes[0].tipo: valor inválido ABSOLUTE. Aceitos: ABSOLUTA, RELATIVA, POTENCIAL.");
        esperarErro(token, valida.replace("\"nota\": 7,", "\"nota\": 11,"), "Nota de Impacto fora da faixa (0 a 10).");
        esperarErro(
                token,
                valida.replace("\"nota\": 7,", "\"nota\": 7.5,"),
                "avaliacao.pontuacoes[0].nota: valor inválido 7.5 (esperado número inteiro).");
        esperarErro(
                token,
                valida.replace("\"atributo\": \"IMPACT\"", "\"atributo\": \"LUCK\""),
                "Atributo desconhecido: LUCK. Aceitos: IMPACT, SCOPE, IRREVERSIBILITY, COMPLEXITY, RESISTANCE,"
                        + " UNPREDICTABILITY, ESCALATION, URGENCY.");
        esperarErro(
                token,
                valida.replace("\"contencao\": \"EASY\"", "\"contencao\": \"FACIL\""),
                "Opção de contenção desconhecida: FACIL. Aceitas: EASY, MODERATE, DIFFICULT, EXTREME, UNDETERMINED.");
        esperarErro(
                token,
                valida.replace("\"SECURITY\", ", "\"MAGIC\", "),
                "Domínio desconhecido: MAGIC. Aceitos: TECHNOLOGY, OPERATIONAL, FINANCIAL, PROFESSIONAL, PERSONAL,"
                        + " REPUTATIONAL, SECURITY, SOCIAL.");
        esperarErro(
                token,
                valida.replace("\"sistemaReferencia\": \"Loja virtual\",", ""),
                "sistemaReferencia: obrigatório.");
        esperarErro(
                token,
                valida.replace("\"sistemaReferencia\": \"Loja virtual\"", "\"sistemaReferencia\": \"   \""),
                "sistemaReferencia: obrigatório.");
        esperarErro(
                token,
                valida.replace("\"titulo\": \"" + titulo + "\"", "\"titulo\": \"" + "x".repeat(201) + "\""),
                "titulo: no máximo 200 caracteres.");
        esperarErro(token, """
                        {"titulo": "%s", "descricao": "x", "sistemaReferencia": "x"}""".formatted(titulo), "avaliacao: obrigatório.");
        String erro = esperarErro(
                token,
                valida.replace("\"resumo\":", "\"nivelAbsoluto\": \"WOLF\", \"resumo\":"),
                "Campo desconhecido: avaliacao.nivelAbsoluto. Aceitos neste ponto: ");
        assertThat(erro).contains("classificacoes", "natureza").doesNotContain("metodologia");

        // Nenhuma das tentativas deixou ameaça gravada.
        assertThat(jdbc.queryForObject("select count(*) from ameaca where titulo = ?", Integer.class, titulo))
                .isZero();
    }

    @Test
    void ferramentaUsaOUsuarioDoContextoDoTransporteMesmoEmOutraThread() throws Exception {
        String titulo = "Outra thread " + UUID.randomUUID();
        Map<String, Object> argumentos = jsonMapper.readValue(AMEACA.formatted(titulo), new TypeReference<>() {});
        var handler = ferramentaRegistrarAmeaca.especificacao().callHandler();
        UUID tokenAcessoId = UUID.fromString(JsonPath.read(criarTokenResposta(outroOperador, "Thread"), "$.id"));
        McpTransportContext contexto = McpTransportContext.create(
                Map.of(ContextoMcp.CHAVE_USUARIO, outroOperador, ContextoMcp.CHAVE_TOKEN_ACESSO, tokenAcessoId));

        ExecutorService outraThread = Executors.newSingleThreadExecutor();
        try {
            CallToolResult resultado = CompletableFuture.supplyAsync(
                            () -> {
                                // Nada no thread-local: o usuário só pode vir do contexto do transporte.
                                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                        .isNull();
                                return handler.apply(
                                        contexto,
                                        CallToolRequest.builder("registrar_ameaca")
                                                .arguments(argumentos)
                                                .build());
                            },
                            outraThread)
                    .get();
            assertThat(resultado.isError()).isFalse();
            String id = extrairId(((TextContent) resultado.content().getFirst()).text());
            assertThat(jdbc.queryForObject("select proprietario_id from ameaca where id = ?::uuid", UUID.class, id))
                    .isEqualTo(((UsuarioAutenticado) outroOperador).getId());
            assertThat(jdbc.queryForObject(
                            "select token_acesso_id from avaliacao where ameaca_id = ?::uuid", UUID.class, id))
                    .isEqualTo(tokenAcessoId);
        } finally {
            outraThread.shutdownNow();
        }
    }

    @Test
    void mcpExigeTokenValido() throws Exception {
        String inicializar = """
                {"jsonrpc": "2.0", "id": 1, "method": "tools/list"}""";
        mvc.perform(post("/mcp")
                        .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inicializar))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
        mcp("sgca_inexistente", inicializar).andExpect(status().isUnauthorized());

        MockHttpSession sessao = (MockHttpSession) mvc.perform(post("/api/v1/auth/login")
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", IntegrationTest.OPERADOR)
                        .param("password", IntegrationTest.SENHA_OPERADOR))
                .andExpect(status().isNoContent())
                .andReturn()
                .getRequest()
                .getSession(false);
        mvc.perform(post("/mcp")
                        .session(sessao)
                        .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inicializar))
                .andExpect(status().isUnauthorized());
    }

    private String esperarErro(String token, String argumentos, String mensagem) throws Exception {
        String texto = JsonPath.read(
                chamar(token, "registrar_ameaca", argumentos)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.result.isError").value(true))
                        .andExpect(jsonPath("$.result.content[0].text").value(startsWith("Ameaça não registrada.")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.result.content[0].text");
        assertThat(texto).contains(mensagem);
        return texto;
    }

    private ResultActions chamar(String token, String ferramenta, String argumentos) throws Exception {
        return mcp(token, """
                {"jsonrpc": "2.0", "id": 3, "method": "tools/call",
                 "params": {"name": "%s", "arguments": %s}}""".formatted(ferramenta, argumentos));
    }

    private ResultActions mcp(String token, String corpo) throws Exception {
        return mvc.perform(post("/mcp")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    /** Registra uma ameaça válida pelo MCP e devolve o id. */
    private String registrar(String token, String titulo) throws Exception {
        String resposta = chamar(token, "registrar_ameaca", AMEACA.formatted(titulo))
                .andExpect(jsonPath("$.result.isError").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return extrairId(JsonPath.read(resposta, "$.result.content[0].text"));
    }

    private String criarToken(UserDetails dono) throws Exception {
        return JsonPath.read(criarTokenResposta(dono, "Claude Code"), "$.token");
    }

    /** Resposta da criação ({@code id}, {@code nome}, {@code token}...). */
    private String criarTokenResposta(UserDetails dono, String nome) throws Exception {
        return mvc.perform(post("/api/v1/access-tokens")
                        .with(user(dono))
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"" + nome + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private static String extrairId(String texto) {
        Matcher id = ID.matcher(texto);
        assertThat(id.find()).as("id na resposta: %s", texto).isTrue();
        return id.group(1);
    }
}
