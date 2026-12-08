package com.sgca.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades gerais {@code sgca.*}. {@code urlPublica} (variável SGCA_URL_PUBLICA) é o endereço do frontend
 * usado nos links do dossiê devolvidos pelo MCP.
 */
@ConfigurationProperties(prefix = "sgca")
public record SgcaProperties(String urlPublica) {

    /** Link do dossiê na interface (rota {@code /ameacas/:id} do frontend). */
    public String linkDossie(Object ameacaId) {
        String base = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
        return base + "/ameacas/" + ameacaId;
    }
}
