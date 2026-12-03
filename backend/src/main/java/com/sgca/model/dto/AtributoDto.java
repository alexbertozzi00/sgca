package com.sgca.model.dto;

public record AtributoDto(
        String codigo, String nome, String descricao, int ordemExibicao, int notaMinima, int notaMaxima) {}
