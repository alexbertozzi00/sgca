package com.sgca.model.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Token na listagem: sem o valor em claro, que só aparece na criação. */
public record TokenAcessoDto(
        UUID id, String nome, String prefixo, OffsetDateTime criadoEm, OffsetDateTime ultimoUsoEm) {}
