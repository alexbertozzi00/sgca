package com.sgca.model.dto;

import com.sgca.model.enums.StatusMetodologia;
import java.util.List;

/**
 * Uma versão de metodologia com seus catálogos, na ordem canônica de exibição. Vocabulários que a versão não
 * define (ex.: natureza e probabilidade na SGCA v0.1) vêm vazios.
 */
public record MetodologiaResponse(
        String codigo,
        String nome,
        String descricao,
        String versao,
        StatusMetodologia status,
        String referenciaEspecificacao,
        List<NivelAmeacaDto> niveisAmeaca,
        List<AtributoDto> atributos,
        List<ItemCatalogoDto> tiposClassificacao,
        List<ItemCatalogoDto> dominios,
        List<ItemCatalogoDto> contencao,
        List<ItemCatalogoDto> comportamento,
        List<ItemCatalogoDto> estadosAmeaca,
        List<ItemCatalogoDto> natureza,
        List<ItemCatalogoDto> probabilidade) {}
