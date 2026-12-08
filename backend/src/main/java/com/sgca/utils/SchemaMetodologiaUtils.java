package com.sgca.utils;

import com.sgca.model.dto.AtributoDto;
import com.sgca.model.dto.ItemCatalogoDto;
import com.sgca.model.dto.MetodologiaResponse;
import com.sgca.model.dto.NivelAmeacaDto;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * JSON Schema gerado de uma versão de metodologia: códigos do catálogo como {@code enum}, notas como inteiros da
 * faixa (também em {@code enum}) e {@code null} para desconhecido/indeterminado. Usado pela ferramenta MCP
 * {@code registrar_ameaca} e, na fase 3, pelo {@code output_config.format} da análise assistida.
 *
 * <p>Só usa o subconjunto aceito pelas saídas estruturadas da API da Anthropic ({@code enum}, {@code anyOf},
 * {@code required}, {@code additionalProperties: false}); limites de tamanho e as regras entre campos (ex.:
 * probabilidade só para riscos) ficam na validação do backend, que é a fonte de verdade.
 */
public final class SchemaMetodologiaUtils {

    private SchemaMetodologiaUtils() {}

    /** Avaliação na versão informada: os campos de {@code NovaAvaliacaoRequest}, exceto a metodologia. */
    public static Map<String, Object> schemaAvaliacao(MetodologiaResponse versao) {
        Map<String, Object> propriedades = new LinkedHashMap<>();
        List<String> obrigatorios = new ArrayList<>();

        propriedades.put(
                "classificacoes",
                lista(
                        objeto(
                                mapa(
                                        "tipo",
                                        texto(
                                                codigos(versao.tiposClassificacao()),
                                                "Tipo: " + rotulos(versao.tiposClassificacao()) + "."),
                                        "nivel",
                                        anulavel(texto(
                                                versao.niveisAmeaca().stream()
                                                        .map(NivelAmeacaDto::codigo)
                                                        .toList(),
                                                "Classe (ordem 1 a "
                                                        + versao.niveisAmeaca().size()
                                                        + "): " + rotulosNiveis(versao.niveisAmeaca())
                                                        + ". null = desconhecida.")),
                                        "justificativa",
                                        textoLivre("Por que esta classe, citando o critério da metodologia.")),
                                List.of("tipo", "nivel", "justificativa")),
                        "Uma entrada por tipo de classificação (sem repetir). Tipos omitidos ficam desconhecidos."));

        propriedades.put(
                "pontuacoes",
                lista(
                        objeto(
                                mapa(
                                        "atributo",
                                        texto(
                                                versao.atributos().stream()
                                                        .map(AtributoDto::codigo)
                                                        .toList(),
                                                "Atributo: " + rotulosAtributos(versao.atributos()) + "."),
                                        "nota",
                                        anulavel(nota(versao.atributos())),
                                        "justificativa",
                                        textoLivre("Por que esta nota, citando a âncora mais próxima.")),
                                List.of("atributo", "nota", "justificativa")),
                        "Uma entrada por atributo (sem repetir). Atributos omitidos ficam indeterminados."));

        if (!versao.natureza().isEmpty()) {
            propriedades.put(
                    "natureza", texto(codigos(versao.natureza()), "Natureza: " + rotulos(versao.natureza()) + "."));
            obrigatorios.add("natureza");
        }
        if (!versao.probabilidade().isEmpty()) {
            propriedades.put(
                    "probabilidade",
                    anulavel(texto(
                            codigos(versao.probabilidade()),
                            "Chance de o risco se materializar: " + rotulos(versao.probabilidade())
                                    + ". Obrigatória para riscos (UNDETERMINED se não for possível estimar);"
                                    + " null para incidentes.")));
        }
        opcional(propriedades, "contencao", versao.contencao(), "Contenção com os recursos de quem enfrenta");
        opcional(propriedades, "comportamento", versao.comportamento(), "Comportamento observado agora");
        opcional(propriedades, "estadoAmeaca", versao.estadosAmeaca(), "Estado da ameaça");
        propriedades.put(
                "recursosDisponiveis",
                textoLivre("Recursos de quem enfrenta a ameaça (equipe, dinheiro, preparo). Base da relativa."));
        propriedades.put("resumo", textoLivre("Resumo da avaliação."));
        propriedades.put("incertezas", textoLivre("O que não se sabe e pode mudar a avaliação."));

        return objeto(propriedades, obrigatorios);
    }

    /** Nova ameaça com a primeira avaliação: os campos de {@code NovaAmeacaRequest}. */
    public static Map<String, Object> schemaNovaAmeaca(MetodologiaResponse versao) {
        Map<String, Object> propriedades = new LinkedHashMap<>();
        propriedades.put("titulo", texto("Título curto da ameaça (até 200 caracteres)."));
        propriedades.put("descricao", texto("O que está acontecendo ou pode acontecer, com o contexto relevante."));
        propriedades.put(
                "sistemaReferencia",
                texto("Estrutura que a ameaça pode atingir e cuja continuidade está em jogo (um produto, um time,"
                        + " uma empresa, uma família...). Obrigatório; a classe é relativa a ele."));
        propriedades.put(
                "dominios",
                lista(
                        texto(codigos(versao.dominios()), "Domínio: " + rotulos(versao.dominios()) + "."),
                        "Domínios afetados, sem repetir."));
        propriedades.put("avaliacao", schemaAvaliacao(versao));
        return objeto(propriedades, List.of("titulo", "descricao", "sistemaReferencia", "avaliacao"));
    }

    private static void opcional(
            Map<String, Object> propriedades, String campo, List<ItemCatalogoDto> opcoes, String descricao) {
        if (!opcoes.isEmpty()) {
            propriedades.put(
                    campo,
                    anulavel(texto(codigos(opcoes), descricao + ": " + rotulos(opcoes) + ". null = não informado.")));
        }
    }

    private static Map<String, Object> objeto(Map<String, Object> propriedades, List<String> obrigatorios) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", propriedades);
        schema.put("required", obrigatorios);
        schema.put("additionalProperties", false);
        return schema;
    }

    private static Map<String, Object> lista(Map<String, Object> itens, String descricao) {
        return mapa("type", "array", "items", itens, "description", descricao);
    }

    private static Map<String, Object> texto(String descricao) {
        return mapa("type", "string", "description", descricao);
    }

    private static Map<String, Object> texto(List<String> aceitos, String descricao) {
        return mapa("type", "string", "enum", aceitos, "description", descricao);
    }

    private static Map<String, Object> textoLivre(String descricao) {
        return anulavel(texto(descricao));
    }

    /** Inteiros da faixa da versão como {@code enum}: dispensa minimum/maximum, que as saídas estruturadas não aceitam. */
    private static Map<String, Object> nota(List<AtributoDto> atributos) {
        int minima = atributos.stream().mapToInt(AtributoDto::notaMinima).min().orElse(0);
        int maxima = atributos.stream().mapToInt(AtributoDto::notaMaxima).max().orElse(10);
        return mapa(
                "type",
                "integer",
                "enum",
                IntStream.rangeClosed(minima, maxima).boxed().toList(),
                "description",
                "Nota inteira de %d a %d pelas âncoras do atributo; 0 = ausência. null = indeterminada."
                        .formatted(minima, maxima));
    }

    /** O valor ou {@code null}. A descrição sobe para o nível externo, onde os modelos a leem. */
    private static Map<String, Object> anulavel(Map<String, Object> schema) {
        Map<String, Object> semDescricao = new LinkedHashMap<>(schema);
        Object descricao = semDescricao.remove("description");
        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("anyOf", List.of(semDescricao, mapa("type", "null")));
        if (descricao != null) {
            resultado.put("description", descricao);
        }
        return resultado;
    }

    /** Mapa na ordem dos pares informados: o schema serializado fica estável entre execuções. */
    private static Map<String, Object> mapa(Object... chavesEValores) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        for (int i = 0; i < chavesEValores.length; i += 2) {
            mapa.put((String) chavesEValores[i], chavesEValores[i + 1]);
        }
        return mapa;
    }

    private static List<String> codigos(List<ItemCatalogoDto> itens) {
        return itens.stream().map(ItemCatalogoDto::codigo).toList();
    }

    private static String rotulos(List<ItemCatalogoDto> itens) {
        return itens.stream().map(i -> i.codigo() + " = " + i.nome()).collect(Collectors.joining(", "));
    }

    private static String rotulosNiveis(List<NivelAmeacaDto> niveis) {
        return niveis.stream().map(n -> n.codigo() + " = " + n.nome()).collect(Collectors.joining(", "));
    }

    private static String rotulosAtributos(List<AtributoDto> atributos) {
        return atributos.stream().map(a -> a.codigo() + " = " + a.nome()).collect(Collectors.joining(", "));
    }
}
