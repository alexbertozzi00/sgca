package com.sgca.utils;

import java.util.Locale;
import java.util.regex.Pattern;

/** Normalização e formato de logins (espelham a constraint do banco). */
public final class LoginUtils {

    private static final Pattern FORMATO = Pattern.compile("^[a-z0-9._-]{3,64}$");

    private LoginUtils() {}

    public static String normalizar(String login) {
        return login == null ? "" : login.strip().toLowerCase(Locale.ROOT);
    }

    public static boolean isValido(String loginNormalizado) {
        return FORMATO.matcher(loginNormalizado).matches();
    }
}
