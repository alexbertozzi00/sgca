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
 * anônima, e a cadeia responde 401. O id do token vai nos {@code details} da autenticação, para as avaliações gravadas
 * pelo MCP registrarem com que token foram feitas.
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
                    .ifPresent(autenticado -> {
                        UsuarioAutenticado principal = new UsuarioAutenticado(autenticado.usuario());
                        principal.eraseCredentials();
                        UsernamePasswordAuthenticationToken autenticacao =
                                UsernamePasswordAuthenticationToken.authenticated(
                                        principal, null, principal.getAuthorities());
                        autenticacao.setDetails(autenticado.tokenAcessoId());
                        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
                        contexto.setAuthentication(autenticacao);
                        SecurityContextHolder.setContext(contexto);
                        repositorioContexto.saveContext(contexto, request, response);
                    });
        }
        chain.doFilter(request, response);
    }
}
