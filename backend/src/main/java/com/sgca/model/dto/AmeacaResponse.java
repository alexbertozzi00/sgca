package com.sgca.model.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Dossiê da ameaça com sua avaliação atual. {@code dominios} são códigos do catálogo. */
public record AmeacaResponse(
        UUID id,
        String titulo,
        String descricao,
        String sistemaReferencia,
        List<String> dominios,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm,
        AvaliacaoResponse avaliacaoAtual) {}
