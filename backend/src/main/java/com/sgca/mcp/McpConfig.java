package com.sgca.mcp;

import io.modelcontextprotocol.server.McpServer.StatelessSyncSpecification;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import java.util.List;
import org.springframework.ai.mcp.customizer.McpServerCustomizer;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStatelessServerTransport;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Servidor MCP (Spring AI, Streamable HTTP sem estado em {@code /mcp}; ver {@code spring.ai.mcp.server.*}). A
 * autenticação é a cadeia {@code /mcp/**} do {@code SegurancaConfig}; aqui só se registram as ferramentas e o
 * caminho do usuário até elas.
 */
@Configuration
public class McpConfig {

    @Bean
    public List<SyncToolSpecification> ferramentasMcp(
            FerramentaObterMetodologia obterMetodologia, FerramentaRegistrarAmeaca registrarAmeaca) {
        return List.of(obterMetodologia.especificacao(), registrarAmeaca.especificacao());
    }

    /** Usuário do token → contexto do transporte (ver {@link ContextoMcp}). */
    @Bean
    public McpServerCustomizer<WebMvcStatelessServerTransport.Builder> extratorUsuarioMcp() {
        return builder -> builder.contextExtractor(ContextoMcp::extrair);
    }

    /**
     * Desliga a validação de entrada do SDK (mensagens em inglês, do validador de JSON Schema): vale a do backend,
     * com mensagens acionáveis em português. O schema continua orientando o agente.
     */
    @Bean
    public McpServerCustomizer<StatelessSyncSpecification> validacaoPeloBackend() {
        return builder -> builder.validateToolInputs(false);
    }
}
