package com.sgca.model.dto;

import com.sgca.model.enums.OrigemAvaliacao;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Item da central de ameaças. {@code arquivadoEm} {@code null} = ameaça ativa; {@code origemUltimaAvaliacao} é a
 * origem da avaliação atual ({@code null} se a ameaça não tiver avaliação).
 */
public record AmeacaResumoDto(
        UUID id,
        String titulo,
        String sistemaReferencia,
        OffsetDateTime criadoEm,
        OffsetDateTime arquivadoEm,
        OrigemAvaliacao origemUltimaAvaliacao) {}
