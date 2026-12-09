package br.com.faro.seguranca;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Protege os e-mails guardados no banco.
 *
 * <ul>
 *   <li>O e-mail é cifrado com AES-256-GCM (um IV aleatório por valor), então quem
 *       copiar o arquivo do banco vê só "v1:..." no lugar do endereço.</li>
 *   <li>Para achar uma conta pelo e-mail sem decifrar a tabela inteira, guardamos ao
 *       lado um "índice cego": HMAC-SHA256 do e-mail normalizado. É determinístico
 *       (o mesmo e-mail sempre dá o mesmo índice), mas sem a chave não dá para
 *       testar e-mails contra ele.</li>
 * </ul>
 *
 * A chave mestra vem de {@code pettrack.seguranca.chave} (variável PETTRACK_CHAVE_DADOS)
 * ou do arquivo {@code config/chave-dados.txt}, criado na primeira execução.
 * Sem essa chave os e-mails não podem ser lidos: faça backup dela.
 */
@Component
public class CifraEmail {
    private static final Logger log = LoggerFactory.getLogger(CifraEmail.class);
    public static final String PREFIXO = "v1:";
    private static final int TAM_IV = 12;
    private static final int TAM_TAG_BITS = 128;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private static volatile CifraEmail atual;

    private final SecretKeySpec chaveCifra;
    private final SecretKeySpec chaveIndice;

    @Autowired
    public CifraEmail(@Value("${pettrack.seguranca.chave:}") String chaveConfigurada,
                      @Value("${pettrack.seguranca.arquivo-chave:config/chave-dados.txt}") String arquivoChave) {
        this(carregarChave(chaveConfigurada, Path.of(arquivoChave)));
    }

    public CifraEmail(byte[] chaveMestra) {
        if (chaveMestra == null || chaveMestra.length < 32) {
            throw new IllegalStateException("A chave de dados precisa ter 32 bytes (256 bits).");
        }
        this.chaveCifra = new SecretKeySpec(derivar(chaveMestra, "pettrack/email/cifra"), "AES");
        this.chaveIndice = new SecretKeySpec(derivar(chaveMestra, "pettrack/email/indice"), "HmacSHA256");
        atual = this;
    }

    /** Usado pelo conversor JPA e pelos callbacks das entidades, que não recebem injeção. */
    public static CifraEmail atual() {
        CifraEmail c = atual;
        if (c == null) throw new IllegalStateException("CifraEmail ainda não foi iniciada.");
        return c;
    }

    public static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean cifrado(String valor) {
        return valor != null && valor.startsWith(PREFIXO);
    }

    public String cifrar(String texto) {
        if (texto == null || cifrado(texto)) return texto;
        try {
            byte[] iv = new byte[TAM_IV];
            ALEATORIO.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, chaveCifra, new GCMParameterSpec(TAM_TAG_BITS, iv));
            byte[] cifrado = c.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            byte[] tudo = ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
            return PREFIXO + Base64.getEncoder().withoutPadding().encodeToString(tudo);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível cifrar o e-mail", e);
        }
    }

    /** Decifra um valor "v1:..."; valores antigos sem o prefixo (texto puro) passam direto. */
    public String decifrar(String valor) {
        if (valor == null || !cifrado(valor)) return valor;
        try {
            byte[] tudo = Base64.getDecoder().decode(valor.substring(PREFIXO.length()));
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, chaveCifra, new GCMParameterSpec(TAM_TAG_BITS, tudo, 0, TAM_IV));
            byte[] texto = c.doFinal(tudo, TAM_IV, tudo.length - TAM_IV);
            return new String(texto, StandardCharsets.UTF_8);
        } catch (AEADBadTagException e) {
            throw new ChaveErrada();
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("E-mail cifrado ilegível no banco", e);
        }
    }

    /** Índice cego (HMAC-SHA256 em hexadecimal, 64 caracteres) do e-mail normalizado. */
    public String indice(String email) {
        if (email == null) return null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(chaveIndice);
            return HexFormat.of().formatHex(mac.doFinal(normalizar(email).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível calcular o índice do e-mail", e);
        }
    }

    /** Versão para logs: "jo***@gmail.com". */
    public static String mascarar(String email) {
        if (email == null || email.isBlank()) return "(vazio)";
        if (cifrado(email)) return "(cifrado)";
        int arroba = email.indexOf('@');
        if (arroba < 0) return email.length() <= 2 ? "***" : email.substring(0, 2) + "***";
        String nome = email.substring(0, arroba);
        String visivel = nome.length() <= 2 ? nome.substring(0, 1) : nome.substring(0, 2);
        return visivel + "***" + email.substring(arroba);
    }

    public static final class ChaveErrada extends IllegalStateException {
        ChaveErrada() {
            super("A chave de dados não é a mesma que cifrou os e-mails do banco. "
                    + "Restaure o backup de config/chave-dados.txt (ou a variável PETTRACK_CHAVE_DADOS).");
        }
    }

    private static byte[] derivar(byte[] chaveMestra, String finalidade) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chaveMestra, "HmacSHA256"));
            return mac.doFinal(finalidade.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] carregarChave(String configurada, Path arquivo) {
        if (configurada != null && !configurada.isBlank()) {
            return decodificar(configurada.strip(), "pettrack.seguranca.chave / PETTRACK_CHAVE_DADOS");
        }
        try {
            if (Files.exists(arquivo)) {
                return decodificar(Files.readString(arquivo, StandardCharsets.UTF_8).strip(), arquivo.toAbsolutePath().toString());
            }
            byte[] nova = new byte[32];
            ALEATORIO.nextBytes(nova);
            Path pasta = arquivo.toAbsolutePath().getParent();
            if (pasta != null) Files.createDirectories(pasta);
            Files.writeString(arquivo, Base64.getEncoder().encodeToString(nova) + System.lineSeparator(), StandardCharsets.UTF_8);
            try {
                Files.setPosixFilePermissions(arquivo, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException | IOException ignorar) {
                // Windows: sem permissões POSIX; o arquivo fica protegido pela pasta do usuário.
            }
            log.warn("""

                    ===== CHAVE DE DADOS CRIADA =====
                    Uma chave nova para cifrar os e-mails foi salva em {}
                    Guarde uma cópia em lugar seguro (fora do Git). Sem ela os e-mails do banco não podem ser lidos.
                    =================================""", arquivo.toAbsolutePath());
            return nova;
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler/criar a chave de dados em " + arquivo.toAbsolutePath(), e);
        }
    }

    private static byte[] decodificar(String base64, String origem) {
        byte[] chave = null;
        try {
            chave = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            try {
                chave = Base64.getUrlDecoder().decode(base64);
            } catch (IllegalArgumentException ignorar) {
                // segue abaixo
            }
        }
        if (chave != null && chave.length == 32) return chave;
        // Texto aleatório longo em outro formato (ex.: gerado pelo painel da hospedagem): vira 32 bytes por SHA-256.
        if (base64.length() >= 40) {
            try {
                return java.security.MessageDigest.getInstance("SHA-256").digest(base64.getBytes(StandardCharsets.UTF_8));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("Chave de dados em " + origem
                + " precisa ser Base64 de 32 bytes (gere com: openssl rand -base64 32).");
    }
}
