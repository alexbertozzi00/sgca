package com.sgca.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Nova ameaça com sua primeira avaliação (persistidas na mesma transação). */
public record NovaAmeacaRequest(
        @NotBlank @Size(max = 200) String titulo,
        @NotBlank @Size(max = 10000) String descricao,
        @NotBlank @Size(max = 200) String sistemaReferencia,
        @Size(max = 20) List<@NotBlank @Size(max = 40) String> dominios,
        @NotNull @Valid NovaAvaliacaoRequest avaliacao) {}
