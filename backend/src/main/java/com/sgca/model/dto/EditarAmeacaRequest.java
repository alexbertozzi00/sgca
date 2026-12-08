package com.sgca.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Nova identificação da ameaça (substitui a anterior). Classificações e notas mudam só por reavaliação. */
public record EditarAmeacaRequest(
        @NotBlank @Size(max = 200) String titulo,
        @NotBlank @Size(max = 10000) String descricao,
        @NotBlank @Size(max = 200) String sistemaReferencia,
        @Size(max = 20) List<@NotBlank @Size(max = 40) String> dominios) {}
