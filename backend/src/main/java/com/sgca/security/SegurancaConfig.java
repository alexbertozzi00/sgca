package com.sgca.security;

import com.sgca.service.TokenAcessoService;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Duas cadeias:
 *
 * <ul>
 *   <li>{@code /mcp/**}: agentes de IA externos, só por token pessoal ({@code Authorization: Bearer}), sem sessão
 *       nem CSRF. Cookie de sessão não autentica aqui.
 *   <li>Demais rotas: sessão (cookie HttpOnly) com login usuário/senha e proteção CSRF no padrão SPA (cookie
 *       XSRF-TOKEN legível pelo frontend, reenviado no header X-XSRF-TOKEN). Token pessoal não autentica aqui.
 * </ul>
 */
@Configuration
public class SegurancaConfig {

    public static final String URL_LOGIN = "/api/v1/auth/login";
    public static final String URL_LOGOUT = "/api/v1/auth/logout";
    public static final String COOKIE_SESSAO = "SGCA_SESSION";
    public static final String URL_MCP = "/mcp/**";

    private static final byte[] CORPO_FALHA_LOGIN = """
            {"type":"about:blank","title":"Unauthorized","status":401,"detail":"Usuário ou senha inválidos."}""".getBytes(StandardCharsets.UTF_8);

    @Bean
    @Order(1)
    public SecurityFilterChain mcpFilterChain(HttpSecurity http, TokenAcessoService tokenAcessoService)
            throws Exception {
        // Contexto só no atributo da requisição: nada é lido nem gravado na sessão HTTP.
        SecurityContextRepository repositorioContexto = new RequestAttributeSecurityContextRepository();
        http.securityMatcher(URL_MCP)
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                // Sem cookies, não há CSRF: o navegador não envia o header Authorization sozinho.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(contexto -> contexto.securityContextRepository(repositorioContexto))
                .addFilterBefore(
                        new FiltroTokenAcesso(tokenAcessoService, repositorioContexto),
                        AnonymousAuthenticationFilter.class)
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, e) -> {
                    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                }))
                .requestCache(cache -> cache.disable())
                .logout(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth.requestMatchers(
                                HttpMethod.GET, "/actuator/health", "/actuator/health/**", "/api/v1/auth/csrf")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .csrf(csrf -> csrf.spa())
                .formLogin(form -> form.loginPage(URL_LOGIN)
                        .loginProcessingUrl(URL_LOGIN)
                        .successHandler((request, response, authentication) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((request, response, exception) -> {
                            response.setStatus(HttpStatus.UNAUTHORIZED.value());
                            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                            response.getOutputStream().write(CORPO_FALHA_LOGIN);
                        })
                        .permitAll())
                .logout(logout -> logout.logoutUrl(URL_LOGOUT)
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
                        .deleteCookies(COOKIE_SESSAO))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .requestCache(cache -> cache.disable())
                .httpBasic(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
