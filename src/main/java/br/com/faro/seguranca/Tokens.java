package br.com.faro.seguranca;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

public final class Tokens {
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Tokens() {}

    public static String novoToken() {
        byte[] b = new byte[32];
        ALEATORIO.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    public static String novoCodigo() {
        return String.format("%06d", ALEATORIO.nextInt(1_000_000));
    }

    public static String sha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String hashDoCodigo(String codigo) {
        byte[] sal = new byte[12];
        ALEATORIO.nextBytes(sal);
        String s = HexFormat.of().formatHex(sal);
        return s + "$" + sha256(s + ":" + codigo);
    }

    public static boolean confere(String codigo, String guardado) {
        int i = guardado.indexOf('$');
        if (i < 0 || codigo == null) return false;
        String esperado = guardado.substring(i + 1);
        String calculado = sha256(guardado.substring(0, i) + ":" + codigo);
        return MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8), calculado.getBytes(StandardCharsets.UTF_8));
    }
}
