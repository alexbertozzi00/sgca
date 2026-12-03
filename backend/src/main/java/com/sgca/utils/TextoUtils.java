package com.sgca.utils;

/** Normalização de textos livres recebidos da API. */
public final class TextoUtils {

    private TextoUtils() {}

    /** Remove espaços das bordas; texto vazio vira {@code null} (campo não informado). */
    public static String limpar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
