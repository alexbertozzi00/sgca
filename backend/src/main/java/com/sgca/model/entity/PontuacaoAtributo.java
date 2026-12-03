package com.sgca.model.entity;

import jakarta.persistence.Embeddable;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Nota de um atributo em uma avaliação. Nota {@code null} = indeterminada (não é zero). */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class PontuacaoAtributo {

    private UUID versaoMetodologiaId;
    private UUID atributoId;
    private Short nota;
    private String justificativa;
}
