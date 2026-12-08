package com.sgca.model.dto;

import com.sgca.model.entity.Usuario;
import java.util.UUID;

/** Resultado da autenticação por token pessoal: o dono (ativo) e o token usado, que as avaliações do MCP gravam. */
public record TokenAutenticadoDto(Usuario usuario, UUID tokenAcessoId) {}
