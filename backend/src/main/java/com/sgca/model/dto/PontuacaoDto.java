package com.sgca.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Nota de um atributo (pelo código). {@code nota} {@code null} = indeterminada. */
public record PontuacaoDto(
        @NotBlank @Size(max = 40) String atributo,
        Integer nota,
        @Size(max = 4000) String justificativa) {}
