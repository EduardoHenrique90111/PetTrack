package br.com.faro.servico;

import br.com.faro.imagem.NormalizadorFoto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Guarda as fotos em disco, sempre como JPEG sem metadados (sem GPS). Em produção, troque por
 * S3 com URL assinada e CDN.
 */
@Service
public class ArmazenamentoFotos {

    /** Extensão das fotos antigas, gravadas com os bytes originais (e o EXIF) antes desta versão. */
    private static final String EXTENSAO_ANTIGA = ".img";

    private final Path pasta;
    private final NormalizadorFoto normalizador;

    public ArmazenamentoFotos(@Value("${faro.fotos.pasta:fotos}") String pasta,
                              @Value("${faro.fotos.max-pixels:40000000}") long maxPixels) throws IOException {
        this.pasta = Path.of(pasta).toAbsolutePath();
        this.normalizador = new NormalizadorFoto(maxPixels);
        Files.createDirectories(this.pasta);
    }

    /** Valida, endireita e regrava a foto sem metadados. Devolve o nome do arquivo e a imagem. */
    public FotoSalva salvar(byte[] bytes) throws IOException {
        NormalizadorFoto.FotoNormalizada foto = normalizador.normalizar(bytes);
        String nome = UUID.randomUUID() + ".jpg";
        Files.write(pasta.resolve(nome), foto.jpeg());
        return new FotoSalva(nome, foto.imagem());
    }

    /** Bytes da foto para publicar. Fotos antigas são limpas na hora, para não vazar o GPS. */
    public byte[] ler(String nome) throws IOException {
        Path p = pasta.resolve(nome).normalize();
        if (!p.startsWith(pasta)) throw new IllegalArgumentException("Caminho inválido");
        byte[] bytes = Files.readAllBytes(p);
        return nome.endsWith(EXTENSAO_ANTIGA) ? normalizador.normalizar(bytes).jpeg() : bytes;
    }

    public record FotoSalva(String nome, BufferedImage imagem) {}
}
