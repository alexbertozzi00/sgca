package com.sgca.security;

import com.sgca.service.TokenAcessoService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Autentica pelo header {@code Authorization: Bearer <token pessoal>}. Token ausente ou inválido deixa a requisição
 * anônima, e a cadeia responde 401.
 *
 * <p>Não é um bean: se fosse, o Spring Boot o registraria também fora da cadeia do MCP.
 */
@RequiredArgsConstructor
class FiltroTokenAcesso extends OncePerRequestFilter {

    private static final String ESQUEMA = "Bearer ";

    private final TokenAcessoService tokenAcessoService;
    private final SecurityContextRepository repositorioContexto;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecalho != null && cabecalho.regionMatches(true, 0, ESQUEMA, 0, ESQUEMA.length())) {
            tokenAcessoService
                    .autenticar(cabecalho.substring(ESQUEMA.length()).strip())
                    .ifPresent(usuario -> {
                        UsuarioAutenticado principal = new UsuarioAutenticado(usuario);
                        principal.eraseCredentials();
                        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
                        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                principal, null, principal.getAuthorities()));
                        SecurityContextHolder.setContext(contexto);
                        repositorioContexto.saveContext(contexto, request, response);
                    });
        }
        chain.doFilter(request, response);
    }
}
