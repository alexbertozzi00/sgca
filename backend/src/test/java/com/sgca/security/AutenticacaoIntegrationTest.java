package com.sgca.security;

import static com.sgca.IntegrationTest.OPERADOR;
import static com.sgca.IntegrationTest.SENHA_OPERADOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sgca.IntegrationTest;
import com.sgca.model.entity.Usuario;
import com.sgca.repository.UsuarioRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@IntegrationTest
class AutenticacaoIntegrationTest {

    static final String OUTRO_OPERADOR = "outro.operador";
    static final String SENHA_OUTRO_OPERADOR = "outra-senha-forte-456";

    @Autowired
    MockMvc mvc;

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void garantirSegundoOperador() {
        if (!usuarioRepository.existsByLogin(OUTRO_OPERADOR)) {
            usuarioRepository.save(new Usuario(OUTRO_OPERADOR, passwordEncoder.encode(SENHA_OUTRO_OPERADOR), null));
        }
    }

    @Test
    void usuarioInicialFoiCriadoComSenhaCriptografada() {
        Usuario usuario = usuarioRepository.findByLogin(OPERADOR).orElseThrow();
        assertThat(usuario.getSenhaHash()).startsWith("{bcrypt}").doesNotContain(SENHA_OPERADOR);
        assertThat(usuario.getNomeExibicao()).isEqualTo("Operador de Teste");
    }

    @Test
    void endpointsProtegidosExigemAutenticacao() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/methodology/current")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginSemTokenCsrfEhRejeitado() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", OPERADOR)
                        .param("password", SENHA_OPERADOR))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginComSenhaErradaRetornaProblemDetail() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", OPERADOR)
                        .param("password", "senha-errada-000"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Usuário ou senha inválidos."));
    }

    @Test
    void fluxoCsrfDaSpaFazLoginELogout() throws Exception {
        // 1. O frontend obtém o cookie XSRF-TOKEN.
        MvcResult resultadoCsrf = mvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andReturn();
        Cookie xsrf = resultadoCsrf.getResponse().getCookie("XSRF-TOKEN");

        // 2. Login reenviando o token no header (padrão SPA); login não diferencia maiúsculas.
        MvcResult login = mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", OPERADOR.toUpperCase())
                        .param("password", SENHA_OPERADOR))
                .andExpect(status().isNoContent())
                .andReturn();
        MockHttpSession sessao = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(sessao).isNotNull();

        // 3. Sessão autenticada acessa a API.
        mvc.perform(get("/api/v1/auth/me").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(OPERADOR))
                .andExpect(jsonPath("$.nomeExibicao").value("Operador de Teste"))
                .andExpect(jsonPath("$.id").isNotEmpty());

        // 4. Logout exige CSRF e invalida a sessão.
        mvc.perform(post("/api/v1/auth/logout").session(sessao)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").session(sessao).with(csrf())).andExpect(status().isNoContent());
        assertThat(sessao.isInvalid()).isTrue();
    }

    @Test
    void identidadeVemDaSessaoENaoDoCliente() throws Exception {
        MockHttpSession sessaoOperador = login(OPERADOR, SENHA_OPERADOR);
        MockHttpSession sessaoOutro = login(OUTRO_OPERADOR, SENHA_OUTRO_OPERADOR);

        String idOperador =
                usuarioRepository.findByLogin(OPERADOR).orElseThrow().getId().toString();
        String idOutro = usuarioRepository
                .findByLogin(OUTRO_OPERADOR)
                .orElseThrow()
                .getId()
                .toString();

        mvc.perform(get("/api/v1/auth/me").session(sessaoOperador).param("id", idOutro))
                .andExpect(jsonPath("$.id").value(idOperador));
        mvc.perform(get("/api/v1/auth/me").session(sessaoOutro))
                .andExpect(jsonPath("$.id").value(idOutro))
                .andExpect(jsonPath("$.login").value(OUTRO_OPERADOR));
    }

    private MockHttpSession login(String login, String senha) throws Exception {
        MvcResult resultado = mvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", login)
                        .param("password", senha))
                .andExpect(status().isNoContent())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }
}
