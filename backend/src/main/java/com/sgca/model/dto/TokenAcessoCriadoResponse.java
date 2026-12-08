package com.sgca.model.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Resposta da criação: única vez em que o {@code token} em claro é devolvido. */
public record TokenAcessoCriadoResponse(UUID id, String nome, String prefixo, OffsetDateTime criadoEm, String token) {}
