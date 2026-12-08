package com.sgca.security;

import static com.sgca.CsrfDeTeste.csrfSpa;
import static org.assertj.core.api.Assertions.assertThat;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class TokenAcessoIntegrationTest {

    static final String OUTRO_OPERADOR = "outro.tokens";
    static final String SENHA_OUTRO_OPERADOR = "senha-forte-dos-tokens";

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
            usuarioRepository.save(new Usuario(OUTRO_OPERADOR, passwordEncoder.encode(SENHA_OUTRO_OPERADOR), null));
        }
        jdbc.update("update usuario set ativo = true where login = ?", OUTRO_OPERADOR);
        operador = usuarioDetailsService.loadUserByUsername(IntegrationTest.OPERADOR);
        outroOperador = usuarioDetailsService.loadUserByUsername(OUTRO_OPERADOR);
    }

    @Test
    void criaTokenExibidoUmaVezEListaSemOSegredo() throws Exception {
        String resposta = mvc.perform(post("/api/v1/access-tokens")
                        .with(user(operador))
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"  Claude Desktop  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Claude Desktop"))
                .andExpect(jsonPath("$.token").value(startsWith("sgca_")))
                .andExpect(jsonPath("$.criadoEm").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = JsonPath.read(resposta, "$.token");
        String id = JsonPath.read(resposta, "$.id");
        assertThat(token).hasSize(48);
        assertThat((String) JsonPath.read(resposta, "$.prefixo")).isEqualTo(token.substring(0, 12));

        mvc.perform(get("/api/v1/access-tokens").with(user(operador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].prefixo").value(token.substring(0, 12)))
                .andExpect(jsonPath("$[0].ultimoUsoEm").doesNotExist())
                .andExpect(jsonPath("$[0].token").doesNotExist())
                .andExpect(jsonPath("$[0].hash").doesNotExist());

        // No banco fica só o hash SHA-256 (hex), nunca o token.
        String hash = jdbc.queryForObject("select hash from token_acesso where id = ?::uuid", String.class, id);
        assertThat(hash).hasSize(64).doesNotContain(token.substring(5));
    }

    @Test
    void criacaoExigeCsrfENome() throws Exception {
        mvc.perform(post("/api/v1/access-tokens")
                        .with(user(operador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Sem CSRF\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/access-tokens")
                        .with(user(operador))
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tokenValidoAutenticaNoMcpComoODonoERegistraUso() throws Exception {
        String token = criarToken(operador, "Claude Code");

        mvc.perform(get("/mcp/eco").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(IntegrationTest.OPERADOR))
                .andExpect(jsonPath("$.nomeExibicao").value("Operador de Teste"));

        mvc.perform(get("/api/v1/access-tokens").with(user(operador)))
                .andExpect(jsonPath("$[0].ultimoUsoEm").isNotEmpty());
    }

    @Test
    void mcpSemTokenValidoResponde401ComDesafioBearer() throws Exception {
        mvc.perform(get("/mcp/eco"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
        mvc.perform(get("/mcp/eco").header(HttpHeaders.AUTHORIZATION, "Bearer sgca_inexistente"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/mcp/eco").header(HttpHeaders.AUTHORIZATION, "Basic b3BlcmFkb3I6c2VuaGE="))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenRevogadoDeixaDeAutenticar() throws Exception {
        String token = criarToken(operador, "Revogar");
        String id = JsonPath.read(
                mvc.perform(get("/api/v1/access-tokens").with(user(operador)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$[0].id");

        mvc.perform(delete("/api/v1/access-tokens/" + id).with(user(operador)).with(csrfSpa()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/mcp/eco").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void naoRevogaNemListaTokenDeOutroOperador() throws Exception {
        String token = criarToken(outroOperador, "Do outro");
        String id = JsonPath.read(
                mvc.perform(get("/api/v1/access-tokens").with(user(outroOperador)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$[0].id");

        mvc.perform(delete("/api/v1/access-tokens/" + id).with(user(operador)).with(csrfSpa()))
                .andExpect(status().isNotFound());
        String listaDoOperador = mvc.perform(get("/api/v1/access-tokens").with(user(operador)))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(listaDoOperador).doesNotContain(id);

        mvc.perform(get("/mcp/eco").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(OUTRO_OPERADOR));
    }

    @Test
    void operadorInativoNaoAutenticaPorToken() throws Exception {
        String token = criarToken(outroOperador, "Inativo");
        jdbc.update("update usuario set ativo = false where login = ?", OUTRO_OPERADOR);

        mvc.perform(get("/mcp/eco").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sessaoNaoAutenticaNoMcpETokenNaoAutenticaNaApi() throws Exception {
        String token = criarToken(operador, "Só MCP");
        MockHttpSession sessao = (MockHttpSession) mvc.perform(post("/api/v1/auth/login")
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", IntegrationTest.OPERADOR)
                        .param("password", IntegrationTest.SENHA_OPERADOR))
                .andExpect(status().isNoContent())
                .andReturn()
                .getRequest()
                .getSession(false);

        mvc.perform(get("/mcp/eco").session(sessao)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
        // Um token não gerencia tokens: criar outro exige sessão.
        mvc.perform(post("/api/v1/access-tokens")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Escalada\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String criarToken(UserDetails dono, String nome) throws Exception {
        String resposta = mvc.perform(post("/api/v1/access-tokens")
                        .with(user(dono))
                        .with(csrfSpa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"" + nome + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }
}
