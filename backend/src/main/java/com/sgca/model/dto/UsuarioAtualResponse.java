package com.sgca.model.dto;

import java.util.UUID;

/** Operador autenticado na sessão atual. */
public record UsuarioAtualResponse(UUID id, String login, String nomeExibicao) {}
