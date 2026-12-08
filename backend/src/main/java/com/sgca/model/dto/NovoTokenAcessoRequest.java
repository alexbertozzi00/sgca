package com.sgca.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code nome} identifica onde o token será usado (ex.: "Claude Desktop do notebook"). */
public record NovoTokenAcessoRequest(
        @NotBlank @Size(max = 80) String nome) {}
