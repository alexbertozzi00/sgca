package com.sgca.model.dto;

import com.sgca.model.enums.TipoClassificacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Classificação de uma avaliação. {@code nivel} é o código do nível; {@code null} = desconhecida. */
public record ClassificacaoDto(
        @NotNull TipoClassificacao tipo,
        @Size(max = 40) String nivel,
        @Size(max = 4000) String justificativa) {}
