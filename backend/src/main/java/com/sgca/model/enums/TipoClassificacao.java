package com.sgca.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TipoClassificacao {
    ABSOLUTA("Absoluta"),
    RELATIVA("Relativa"),
    POTENCIAL("Potencial");

    private final String rotulo;
}
