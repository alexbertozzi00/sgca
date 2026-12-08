package com.sgca.model.dto;

import java.util.List;

/** Atributo do perfil com suas âncoras de pontuação em ordem de nota (vazia nas versões sem âncoras). */
public record AtributoDto(
        String codigo,
        String nome,
        String descricao,
        int ordemExibicao,
        int notaMinima,
        int notaMaxima,
        List<AncoraAtributoDto> ancoras) {}
