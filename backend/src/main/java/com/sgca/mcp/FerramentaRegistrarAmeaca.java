package com.sgca.mcp;

import com.sgca.config.SgcaProperties;
import com.sgca.model.dto.AmeacaResponse;
import com.sgca.model.dto.AvaliacaoResponse;
import com.sgca.model.dto.ClassificacaoDto;
import com.sgca.model.dto.ItemCatalogoDto;
import com.sgca.model.dto.MetodologiaResponse;
import com.sgca.model.dto.NivelAmeacaDto;
import com.sgca.model.dto.NovaAmeacaRequest;
import com.sgca.model.enums.OrigemAvaliacao;
import com.sgca.security.UsuarioAutenticado;
import com.sgca.service.AmeacaService;
import com.sgca.service.MetodologiaService;
import com.sgca.utils.SchemaMetodologiaUtils;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code registrar_ameaca}: cria a ameaça e a primeira avaliação ({@code origem = AGENTE_IA}, com o token usado) em
 * nome do dono do token, pelo mesmo {@link AmeacaService#criar} do {@code POST /api/v1/threats}. A validação é a do backend (Bean
 * Validation do {@link NovaAmeacaRequest} + regras do service); falhas voltam como erro da ferramenta
 * ({@code isError}) com o campo, o valor recebido e os aceitos, para o agente se corrigir sozinho.
 *
 * <p>O schema de entrada é gerado da versão vigente na inicialização ({@link SchemaMetodologiaUtils}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FerramentaRegistrarAmeaca {

    static final String NOME = "registrar_ameaca";

    /** O MCP classifica sempre na metodologia SGCA, na versão vigente. */
    static final String METODOLOGIA = "SGCA";

    private final AmeacaService ameacaService;
    private final MetodologiaService metodologiaService;
    private final JsonMapper jsonMapper;
    private final Validator validator;
    private final SgcaProperties sgcaProperties;

    SyncToolSpecification especificacao() {
        MetodologiaResponse versao = metodologiaService.buscarVersaoAtual(METODOLOGIA);
        // Rejeita campos fora do contrato e notas fracionárias, em vez de ignorá-los ou truncá-los em silêncio.
        JsonMapper conversor = jsonMapper
                .rebuild()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                .build();

        Tool ferramenta = Tool.builder(NOME, SchemaMetodologiaUtils.schemaNovaAmeaca(versao))
                .title("Registrar ameaça")
                .description(("Registra uma nova ameaça com a primeira avaliação na metodologia %s v%s, em nome do"
                                + " usuário dono do token; a avaliação fica com origem AGENTE_IA e aparece no dossiê"
                                + " da interface. Antes de chamar: (1) chame obter_metodologia e classifique seguindo"
                                + " as regras, as âncoras e os casos de calibração dela; (2) confirme com o usuário que"
                                + " a ameaça ainda não foi registrada, para não criar duplicata; (3) apresente a"
                                + " proposta completa (sistema de referência, natureza, probabilidade, classes e"
                                + " notas com justificativas) e só registre depois que o usuário confirmar. Use null"
                                + " para o que for desconhecido ou indeterminado, nunca 0. Se a chamada for rejeitada,"
                                + " a mensagem diz o campo, o valor recebido e os aceitos: corrija e chame de novo.")
                        .formatted(versao.codigo(), versao.versao()))
                .annotations(ToolAnnotations.builder()
                        .readOnlyHint(false)
                        .destructiveHint(false)
                        .idempotentHint(false)
                        .openWorldHint(false)
                        .build())
                .build();
        return SyncToolSpecification.builder()
                .tool(ferramenta)
                .callHandler((contexto, requisicao) -> registrar(contexto, requisicao, conversor, versao))
                .build();
    }

    private CallToolResult registrar(
            McpTransportContext contexto,
            CallToolRequest requisicao,
            JsonMapper conversor,
            MetodologiaResponse versao) {
        UsuarioAutenticado usuario = ContextoMcp.usuario(contexto);
        UUID tokenAcessoId = ContextoMcp.tokenAcessoId(contexto);

        NovaAmeacaRequest request;
        try {
            request = conversor.convertValue(comMetodologia(requisicao.arguments()), NovaAmeacaRequest.class);
        } catch (JacksonException e) {
            return erro(descrever(e));
        }

        List<String> violacoes = validator.validate(request).stream()
                .map(FerramentaRegistrarAmeaca::descrever)
                .sorted()
                .toList();
        if (!violacoes.isEmpty()) {
            return erro(String.join("\n", violacoes));
        }

        try {
            AmeacaResponse criada =
                    ameacaService.criar(usuario.getId(), OrigemAvaliacao.AGENTE_IA, tokenAcessoId, request);
            log.info("Ameaça {} registrada via MCP pelo usuário {}", criada.id(), usuario.getId());
            return CallToolResult.builder()
                    .addTextContent(resumir(criada, versao))
                    .isError(false)
                    .build();
        } catch (ResponseStatusException e) {
            return erro(e.getReason());
        }
    }

    /** A metodologia não faz parte da entrada: o MCP registra sempre na SGCA vigente. */
    private static Map<String, Object> comMetodologia(Map<String, Object> argumentos) {
        Map<String, Object> copia = new LinkedHashMap<>(Objects.requireNonNullElse(argumentos, Map.of()));
        if (copia.get("avaliacao") instanceof Map<?, ?> avaliacao) {
            Map<Object, Object> comMetodologia = new LinkedHashMap<>(avaliacao);
            comMetodologia.put("metodologia", METODOLOGIA);
            copia.put("avaliacao", comMetodologia);
        }
        return copia;
    }

    private String resumir(AmeacaResponse ameaca, MetodologiaResponse versao) {
        AvaliacaoResponse avaliacao = ameaca.avaliacaoAtual();
        Map<String, NivelAmeacaDto> niveis =
                versao.niveisAmeaca().stream().collect(Collectors.toMap(NivelAmeacaDto::codigo, Function.identity()));
        StringBuilder texto = new StringBuilder()
                .append("Ameaça registrada (origem ")
                .append(avaliacao.origem())
                .append(", metodologia ")
                .append(avaliacao.metodologia())
                .append(" v")
                .append(avaliacao.versaoMetodologia())
                .append(").\nId: ")
                .append(ameaca.id())
                .append("\nTítulo: ")
                .append(ameaca.titulo())
                .append("\nSistema de referência: ")
                .append(ameaca.sistemaReferencia());
        if (avaliacao.natureza() != null) {
            texto.append("\nNatureza: ").append(rotulo(avaliacao.natureza(), versao.natureza()));
        }
        if (avaliacao.probabilidade() != null) {
            texto.append("\nProbabilidade: ").append(rotulo(avaliacao.probabilidade(), versao.probabilidade()));
        }
        for (ClassificacaoDto classificacao : avaliacao.classificacoes()) {
            NivelAmeacaDto nivel = classificacao.nivel() == null ? null : niveis.get(classificacao.nivel());
            texto.append("\nClassificação ")
                    .append(classificacao.tipo().getRotulo().toLowerCase())
                    .append(": ")
                    .append(
                            nivel == null
                                    ? "desconhecida"
                                    : "%s (%s, %d/%d)"
                                            .formatted(
                                                    nivel.codigo(),
                                                    nivel.nome(),
                                                    nivel.ordem(),
                                                    versao.niveisAmeaca().size()));
        }
        return texto.append("\nDossiê: ")
                .append(sgcaProperties.linkDossie(ameaca.id()))
                .toString();
    }

    private static String rotulo(String codigo, List<ItemCatalogoDto> opcoes) {
        return opcoes.stream()
                .filter(o -> o.codigo().equals(codigo))
                .findFirst()
                .map(o -> "%s (%s)".formatted(o.codigo(), o.nome()))
                .orElse(codigo);
    }

    private static CallToolResult erro(String mensagem) {
        return CallToolResult.builder()
                .addTextContent("Ameaça não registrada. " + mensagem)
                .isError(true)
                .build();
    }

    /** Erro de conversão dos argumentos (campo desconhecido, tipo errado, valor fora do enum). */
    private static String descrever(JacksonException e) {
        String campo = caminho(e);
        if (e instanceof UnrecognizedPropertyException desconhecido) {
            return "Campo desconhecido: %s. Aceitos neste ponto: %s."
                    .formatted(
                            campo,
                            desconhecido.getKnownPropertyIds().stream()
                                    .map(String::valueOf)
                                    .filter(nome -> !nome.equals("metodologia"))
                                    .collect(Collectors.joining(", ")));
        }
        if (e instanceof InvalidFormatException formato
                && formato.getTargetType().isEnum()) {
            return "%s: valor inválido %s. Aceitos: %s."
                    .formatted(
                            campo,
                            formato.getValue(),
                            Arrays.stream(formato.getTargetType().getEnumConstants())
                                    .map(String::valueOf)
                                    .collect(Collectors.joining(", ")));
        }
        if (e instanceof InvalidFormatException formato) {
            return "%s: valor inválido %s (esperado %s)."
                    .formatted(campo, formato.getValue(), tipoEsperado(formato.getTargetType()));
        }
        if (e instanceof MismatchedInputException tipo && tipo.getTargetType() != null) {
            return "%s: tipo inválido (esperado %s).".formatted(campo, tipoEsperado(tipo.getTargetType()));
        }
        return campo + ": valor inválido.";
    }

    /** Violação de Bean Validation, com o caminho do campo na entrada da ferramenta. */
    private static String descrever(ConstraintViolation<NovaAmeacaRequest> violacao) {
        String campo = violacao.getPropertyPath().toString().replace(".<list element>", "");
        Annotation restricao = violacao.getConstraintDescriptor().getAnnotation();
        if (restricao instanceof NotBlank || restricao instanceof NotNull) {
            return campo + ": obrigatório.";
        }
        if (restricao instanceof Size tamanho) {
            boolean lista = violacao.getInvalidValue() instanceof Collection<?>;
            return "%s: no máximo %d %s.".formatted(campo, tamanho.max(), lista ? "itens" : "caracteres");
        }
        return campo + ": " + violacao.getMessage();
    }

    private static String caminho(JacksonException e) {
        String caminho = e.getPath().stream()
                .map(r -> r.getPropertyName() != null ? "." + r.getPropertyName() : "[" + r.getIndex() + "]")
                .collect(Collectors.joining());
        return caminho.startsWith(".") ? caminho.substring(1) : caminho.isEmpty() ? "(argumentos)" : caminho;
    }

    private static String tipoEsperado(Class<?> tipo) {
        if (Number.class.isAssignableFrom(tipo) || tipo.isPrimitive()) {
            return "número inteiro";
        }
        if (Collection.class.isAssignableFrom(tipo)) {
            return "lista";
        }
        if (tipo == String.class) {
            return "texto";
        }
        return "objeto";
    }
}
