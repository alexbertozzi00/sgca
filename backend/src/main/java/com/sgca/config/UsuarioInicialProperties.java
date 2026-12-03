package com.sgca.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

/**
 * Usuário criado na inicialização, se ainda não existir. Propriedades {@code sgca.bootstrap.*}
 * (variáveis SGCA_BOOTSTRAP_USERNAME, SGCA_BOOTSTRAP_PASSWORD, SGCA_BOOTSTRAP_DISPLAY_NAME).
 */
@ConfigurationProperties(prefix = "sgca.bootstrap")
public record UsuarioInicialProperties(
        @Name("username") String login,
        @Name("password") String senha,
        @Name("display-name") String nomeExibicao) {

    public boolean isConfigurado() {
        return login != null && !login.isBlank();
    }
}
