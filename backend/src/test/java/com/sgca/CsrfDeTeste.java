package com.sgca;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Token CSRF válido no padrão SPA (cookie XSRF-TOKEN igual ao header X-XSRF-TOKEN), validado pelo filtro real.
 *
 * <p>Não usar {@code SecurityMockMvcRequestPostProcessors.csrf()}: ele substitui o CsrfTokenRepository do
 * contexto compartilhado e o cookie XSRF-TOKEN deixa de ser emitido nos testes seguintes.
 */
public final class CsrfDeTeste {

    private static final String TOKEN = "token-csrf-de-teste";

    private CsrfDeTeste() {}

    public static RequestPostProcessor csrfSpa() {
        return request -> {
            request.setCookies(new Cookie("XSRF-TOKEN", TOKEN));
            request.addHeader("X-XSRF-TOKEN", TOKEN);
            return request;
        };
    }
}
