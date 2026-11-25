package br.com.faro.servico;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Guarda as fotos em disco. Em produção, troque por S3 com URL assinada e CDN. */
@Service
public class ArmazenamentoFotos {

    private final Path pasta;

    public ArmazenamentoFotos(@Value("${faro.fotos.pasta:fotos}") String pasta) throws IOException {
        this.pasta = Path.of(pasta).toAbsolutePath();
        Files.createDirectories(this.pasta);
    }

    /** Lê a imagem (para validar) e salva os bytes originais. Devolve o nome do arquivo. */
    public FotoSalva salvar(byte[] bytes) throws IOException {
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
        if (img == null) {
            throw new IllegalArgumentException("Arquivo não é uma imagem válida (use JPG ou PNG).");
        }
        String nome = UUID.randomUUID() + ".img";
        Files.write(pasta.resolve(nome), bytes);
        return new FotoSalva(nome, img);
    }

    public byte[] ler(String nome) throws IOException {
        Path p = pasta.resolve(nome).normalize();
        if (!p.startsWith(pasta)) throw new IllegalArgumentException("Caminho inválido");
        return Files.readAllBytes(p);
    }

    public record FotoSalva(String nome, BufferedImage imagem) {}
}
