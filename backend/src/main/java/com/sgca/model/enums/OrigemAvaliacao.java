package com.sgca.model.enums;

/** Como a avaliação foi produzida. Não muda para MANUAL só porque o operador editou uma sugestão da IA. */
public enum OrigemAvaliacao {
    MANUAL,
    /** Sugestão da IA revisada e confirmada pelo operador na interface. */
    ASSISTIDA_IA,
    /** Gravada diretamente por um agente de IA externo (MCP), em nome do dono do token, sem revisão prévia. */
    AGENTE_IA
}
