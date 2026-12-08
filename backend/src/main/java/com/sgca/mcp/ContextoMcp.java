package com.sgca.mcp;

import com.sgca.security.UsuarioAutenticado;
import io.modelcontextprotocol.common.McpTransportContext;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * Leva o usuário do token até as ferramentas MCP. O transporte extrai o usuário da requisição HTTP (atributo gravado
 * pela cadeia do {@code /mcp/**}) ainda na thread do servlet e o põe no {@link McpTransportContext}, que o SDK
 * entrega a cada ferramenta. Assim a ferramenta não depende do {@code SecurityContextHolder} (thread-local), que
 * não estaria preenchido se o SDK executasse o handler em outra thread.
 */
final class ContextoMcp {

    static final String CHAVE_USUARIO = "sgca.usuario";

    private ContextoMcp() {}

    /** Extrator registrado no transporte (uma vez por requisição HTTP). */
    static McpTransportContext extrair(ServerRequest request) {
        return request.attribute(RequestAttributeSecurityContextRepository.DEFAULT_REQUEST_ATTR_NAME)
                .filter(SecurityContext.class::isInstance)
                .map(contexto -> ((SecurityContext) contexto).getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(UsuarioAutenticado.class::isInstance)
                .map(usuario -> McpTransportContext.create(Map.of(CHAVE_USUARIO, usuario)))
                .orElse(McpTransportContext.EMPTY);
    }

    /** Dono do token. A cadeia de segurança já barra requisições sem token (401), então a ausência é um defeito. */
    static UsuarioAutenticado usuario(McpTransportContext contexto) {
        return Optional.ofNullable(contexto.get(CHAVE_USUARIO))
                .map(UsuarioAutenticado.class::cast)
                .orElseThrow(() -> new IllegalStateException("Requisição MCP sem usuário autenticado no contexto."));
    }
}
