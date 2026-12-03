package com.sgca.model.entity;

import com.sgca.model.enums.TipoClassificacao;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Classificação absoluta, relativa ou potencial de uma avaliação. Nível {@code null} = desconhecida. */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class ClassificacaoAvaliacao {

    private UUID versaoMetodologiaId;

    @Enumerated(EnumType.STRING)
    private TipoClassificacao tipo;

    private UUID nivelAmeacaId;
    private String justificativa;
}
