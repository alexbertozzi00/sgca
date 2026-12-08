package com.sgca.model.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Item da central de ameaças. {@code arquivadoEm} {@code null} = ameaça ativa. */
public record AmeacaResumoDto(
        UUID id, String titulo, String sistemaReferencia, OffsetDateTime criadoEm, OffsetDateTime arquivadoEm) {}
