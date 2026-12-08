package com.sgca.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Avaliação na versão vigente da metodologia informada. Classificações e atributos omitidos são
 * gravados como desconhecidos/indeterminados. Natureza e probabilidade seguem as regras da versão (validadas no
 * service): natureza obrigatória quando a versão a define; probabilidade obrigatória para riscos e vazia para
 * incidentes.
 */
public record NovaAvaliacaoRequest(
        @NotBlank @Size(max = 40) String metodologia,
        @Size(max = 10) List<@NotNull @Valid ClassificacaoDto> classificacoes,
        @Size(max = 50) List<@NotNull @Valid PontuacaoDto> pontuacoes,
        @Size(max = 40) String natureza,
        @Size(max = 40) String probabilidade,
        @Size(max = 40) String contencao,
        @Size(max = 40) String comportamento,
        @Size(max = 40) String estadoAmeaca,
        @Size(max = 4000) String recursosDisponiveis,
        @Size(max = 4000) String resumo,
        @Size(max = 4000) String incertezas) {}
