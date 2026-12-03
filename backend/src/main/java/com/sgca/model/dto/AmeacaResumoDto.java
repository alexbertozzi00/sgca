package com.sgca.model.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AmeacaResumoDto(UUID id, String titulo, String sistemaReferencia, OffsetDateTime criadoEm) {}
