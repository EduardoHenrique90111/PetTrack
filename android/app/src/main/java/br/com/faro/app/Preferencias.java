package br.com.faro.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class Preferencias {
    private static final String ARQUIVO = "pettrack";

    private Preferencias() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    public static String servidor(Context c) {
        return sp(c).getString("servidor", BuildConfig.API_PADRAO);
    }

    public static void salvarServidor(Context c, String url) {
        sp(c).edit().putString("servidor", url.trim().replaceAll("/+$", "")).apply();
    }

    public static String contato(Context c) {
        return sp(c).getString("contato", "");
    }

    public static void salvarContato(Context c, String contato) {
        sp(c).edit().putString("contato", contato.trim()).apply();
    }

    public static String token(Context c) {
        return sp(c).getString("token", "");
    }

    public static void salvarToken(Context c, String token) {
        sp(c).edit().putString("token", token == null ? "" : token).apply();
    }

    public static boolean conectado(Context c) {
        return !token(c).isEmpty();
    }

    public static long ultimoAvisoVisto(Context c) {
        return sp(c).getLong("ultimoAviso", 0);
    }

    public static void salvarUltimoAvisoVisto(Context c, long id) {
        sp(c).edit().putLong("ultimoAviso", id).apply();
    }
}
