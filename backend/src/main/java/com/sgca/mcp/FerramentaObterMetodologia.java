package com.sgca.mcp;

import com.sgca.model.dto.MetodologiaResponse;
import com.sgca.service.MetodologiaService;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code obter_metodologia}: a versão vigente da SGCA, com o catálogo do banco (JSON compacto) e a especificação em
 * markdown (regras de classificação e casos de calibração). A especificação é o arquivo apontado por
 * {@code referencia_especificacao}, copiado de {@code docs/methodology} para o classpath no build.
 *
 * <p>O texto é montado na inicialização: o catálogo só muda por migration, e um arquivo de especificação ausente
 * impede a aplicação de subir em vez de falhar na primeira chamada.
 */
@Component
@RequiredArgsConstructor
public class FerramentaObterMetodologia {

    static final String NOME = "obter_metodologia";

    private final MetodologiaService metodologiaService;
    private final JsonMapper jsonMapper;

    SyncToolSpecification especificacao() {
        MetodologiaResponse versao = metodologiaService.buscarVersaoAtual(FerramentaRegistrarAmeaca.METODOLOGIA);
        String catalogo = "Catálogo da metodologia %s v%s (JSON; use os códigos, não os nomes):\n%s"
                .formatted(versao.codigo(), versao.versao(), jsonMapper.writeValueAsString(versao));
        String especificacao = lerEspecificacao(versao.referenciaEspecificacao());
        CallToolResult resultado = CallToolResult.builder()
                .addTextContent(catalogo)
                .addTextContent(especificacao)
                .isError(false)
                .build();

        Tool ferramenta = Tool.builder(
                        NOME, Map.of("type", "object", "properties", Map.of(), "additionalProperties", false))
                .title("Obter a metodologia SGCA")
                .description("Devolve a versão vigente da metodologia SGCA de classificação de ameaças: o catálogo"
                        + " (classes em ordem, atributos com as âncoras de nota, natureza, probabilidade, contenção,"
                        + " comportamento, estado e domínios) e a especificação completa, com as regras de"
                        + " classificação e os casos de calibração. Chame antes de propor ou registrar qualquer"
                        + " classificação e siga as regras e as âncoras dela.")
                .annotations(ToolAnnotations.builder()
                        .readOnlyHint(true)
                        .destructiveHint(false)
                        .idempotentHint(true)
                        .openWorldHint(false)
                        .build())
                .build();
        return SyncToolSpecification.builder()
                .tool(ferramenta)
                .callHandler((contexto, requisicao) -> resultado)
                .build();
    }

    private static String lerEspecificacao(String caminho) {
        try {
            return new ClassPathResource(caminho).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Especificação da metodologia ausente do classpath: " + caminho
                            + " (o build copia docs/methodology; veja o pom.xml).",
                    e);
        }
    }
}
