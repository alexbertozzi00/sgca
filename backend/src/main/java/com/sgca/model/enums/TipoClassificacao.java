package com.sgca.model.enums;

public enum TipoClassificacao {
    ABSOLUTA("Absoluta"),
    RELATIVA("Relativa"),
    POTENCIAL("Potencial");

    private final String rotulo;

    TipoClassificacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
