package com.sgca.model.dto;

import java.util.UUID;

/**
 * Origem da avaliação atual (a mais recente) de uma ameaça, para a central. Resultado de consulta nativa: a origem
 * chega como texto (nome do {@code OrigemAvaliacao}).
 */
public record OrigemUltimaAvaliacaoDto(UUID ameacaId, String origem) {}
