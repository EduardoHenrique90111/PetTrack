package br.com.faro.servico;

import br.com.faro.imagem.NormalizadorFoto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Guarda as fotos no banco (tabela foto), para elas sobreviverem a reinícios em hospedagens
 * sem disco permanente, como o Render. Fotos antigas que ainda estão na pasta continuam sendo lidas.
 */
@Service
public class ArmazenamentoFotos {
    private static final String EXTENSAO_ANTIGA = ".img";

    private final Path pasta;
    private final NormalizadorFoto normalizador;
    private final JdbcTemplate jdbc;

    /** Só com a pasta (usado em testes de imagem). */
    public ArmazenamentoFotos(String pasta, long maxPixels) throws IOException {
        this(pasta, maxPixels, null);
    }

    @Autowired
    public ArmazenamentoFotos(@Value("${faro.fotos.pasta:fotos}") String pasta,
                              @Value("${faro.fotos.max-pixels:40000000}") long maxPixels,
                              JdbcTemplate jdbc) throws IOException {
        this.pasta = Path.of(pasta).toAbsolutePath();
        this.normalizador = new NormalizadorFoto(maxPixels);
        this.jdbc = jdbc;
        Files.createDirectories(this.pasta);
    }

    public FotoSalva salvar(byte[] bytes) throws IOException {
        NormalizadorFoto.FotoNormalizada foto = normalizador.normalizar(bytes);
        String nome = UUID.randomUUID() + ".jpg";
        if (jdbc != null) {
            jdbc.update("INSERT INTO foto (nome, dados, criada_em) VALUES (?, ?, ?)",
                    nome, foto.jpeg(), Timestamp.from(Instant.now()));
        } else {
            Files.write(pasta.resolve(nome), foto.jpeg());
        }
        return new FotoSalva(nome, foto.imagem());
    }

    /** Foto de perfil: sem metadados, recortada em quadrado e reduzida para lado x lado. */
    public String salvarAvatar(byte[] bytes, int lado) throws IOException {
        NormalizadorFoto.FotoNormalizada foto = normalizador.normalizar(bytes);
        byte[] jpeg = NormalizadorFoto.jpegSemMetadados(NormalizadorFoto.quadrado(foto.imagem(), lado));
        String nome = "perfil-" + UUID.randomUUID() + ".jpg";
        if (jdbc != null) {
            jdbc.update("INSERT INTO foto (nome, dados, criada_em) VALUES (?, ?, ?)",
                    nome, jpeg, Timestamp.from(Instant.now()));
        } else {
            Files.write(pasta.resolve(nome), jpeg);
        }
        return nome;
    }

    public byte[] ler(String nome) throws IOException {
        if (jdbc != null) {
            List<byte[]> doBanco = jdbc.query("SELECT dados FROM foto WHERE nome = ?",
                    (rs, i) -> rs.getBytes(1), nome);
            if (!doBanco.isEmpty()) return doBanco.get(0);
        }
        Path p = pasta.resolve(nome).normalize();
        if (!p.startsWith(pasta)) throw new IllegalArgumentException("Caminho inválido");
        byte[] bytes = Files.readAllBytes(p);
        return nome.endsWith(EXTENSAO_ANTIGA) ? normalizador.normalizar(bytes).jpeg() : bytes;
    }

    /** Apaga uma foto que não é mais usada. Falhas são ignoradas: sobra só um arquivo a mais. */
    public void apagar(String nome) {
        if (nome == null || nome.isBlank()) return;
        if (jdbc != null) {
            try {
                jdbc.update("DELETE FROM foto WHERE nome = ?", nome);
            } catch (DataAccessException e) {
                // tudo bem
            }
        }
        try {
            Path p = pasta.resolve(nome).normalize();
            if (p.startsWith(pasta) && !p.equals(pasta)) Files.deleteIfExists(p);
        } catch (IOException | RuntimeException e) {
            // tudo bem
        }
    }

    public record FotoSalva(String nome, BufferedImage imagem) {}
}
