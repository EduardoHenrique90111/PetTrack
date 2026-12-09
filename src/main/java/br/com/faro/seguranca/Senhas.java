package br.com.faro.seguranca;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

/**
 * Senhas das contas: guardadas só como hash PBKDF2-HMAC-SHA256 com sal aleatório.
 * Formato: pbkdf2-sha256$iteracoes$sal$hash (Base64). O número de iterações fica no texto,
 * então dá para aumentar no futuro sem invalidar as senhas antigas.
 */
public final class Senhas {
    static final int ITERACOES = 100_000;
    private static final int TAM_SAL = 16;
    private static final int TAM_HASH_BITS = 256;
    public static final int MINIMO = 8;
    public static final int MAXIMO = 128;
    private static final SecureRandom ALEATORIO = new SecureRandom();
    /** Usado para gastar o mesmo tempo quando a conta não existe (não revela quais e-mails têm conta). */
    private static final String FICTICIA = gerar("senha-ficticia-para-tempo-constante");

    private Senhas() {}

    public static String gerar(String senha) {
        byte[] sal = new byte[TAM_SAL];
        ALEATORIO.nextBytes(sal);
        byte[] hash = pbkdf2(senha, sal, ITERACOES);
        Base64.Encoder b64 = Base64.getEncoder().withoutPadding();
        return "pbkdf2-sha256$" + ITERACOES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash);
    }

    public static boolean confere(String senha, String guardado) {
        if (senha == null) senha = "";
        if (guardado == null) {
            confere(senha, FICTICIA);
            return false;
        }
        String[] p = guardado.split("\\$");
        if (p.length != 4 || !p[0].equals("pbkdf2-sha256")) return false;
        try {
            int iteracoes = Integer.parseInt(p[1]);
            byte[] sal = Base64.getDecoder().decode(p[2]);
            byte[] esperado = Base64.getDecoder().decode(p[3]);
            return MessageDigest.isEqual(esperado, pbkdf2(senha, sal, iteracoes));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Regras mínimas: 8 a 128 caracteres, com letra e número, e diferente do e-mail. */
    public static void validar(String senha, String email) {
        if (senha == null || senha.length() < MINIMO) {
            throw new IllegalArgumentException("A senha precisa ter pelo menos " + MINIMO + " caracteres.");
        }
        if (senha.length() > MAXIMO) throw new IllegalArgumentException("A senha pode ter no máximo " + MAXIMO + " caracteres.");
        if (!senha.matches(".*\\p{L}.*") || !senha.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Use letras e números na senha.");
        }
        if (email != null) {
            String s = senha.toLowerCase(Locale.ROOT);
            String e = email.toLowerCase(Locale.ROOT);
            int arroba = e.indexOf('@');
            if (s.equals(e) || (arroba > 0 && s.equals(e.substring(0, arroba)))) {
                throw new IllegalArgumentException("A senha não pode ser igual ao seu e-mail.");
            }
        }
    }

    private static byte[] pbkdf2(String senha, byte[] sal, int iteracoes) {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), sal, iteracoes, TAM_HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponível", e);
        } finally {
            spec.clearPassword();
        }
    }
}
