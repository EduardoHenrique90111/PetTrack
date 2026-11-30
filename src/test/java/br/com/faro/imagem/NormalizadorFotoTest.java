package br.com.faro.imagem;

import br.com.faro.servico.ArmazenamentoFotos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static br.com.faro.FotosSinteticas.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NormalizadorFotoTest {

    private final MetadadosFoto metadados = new MetadadosFoto();
    private final byte[] fotoComGps = ler("/foto-com-gps.jpg");

    @Test
    void regravaSemGpsNemData() throws Exception {
        assertThat(metadados.ler(fotoComGps).temLocal()).isTrue();

        var f = new NormalizadorFoto(NormalizadorFoto.MAX_PIXELS_PADRAO).normalizar(fotoComGps);

        MetadadosFoto.Dados depois = metadados.ler(f.jpeg());
        assertThat(depois.temLocal()).isFalse();
        assertThat(depois.tiradaEm()).isNull();
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(f.jpeg()));
        assertThat(img.getWidth()).isEqualTo(f.imagem().getWidth());
    }

    @Test
    void recusaFotoComPixelsDemais() throws Exception {
        byte[] png = png(animal(GRAMA, CARAMELO, null, 640, 480));   // 0,3 megapixel
        assertThatThrownBy(() -> new NormalizadorFoto(200_000).normalizar(png))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("grande demais");
        assertThat(new NormalizadorFoto(400_000).normalizar(png).imagem().getWidth()).isEqualTo(640);
    }

    @Test
    void recusaArquivoQueNaoEhImagem() {
        assertThatThrownBy(() -> new NormalizadorFoto(1_000_000).normalizar("texto".getBytes()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("imagem válida");
    }

    @Test
    void orientacaoExifDeixaOAnimalEmPe() {
        // Imagem 3x2 com cores diferentes nos cantos; cada orientação leva o canto certo ao topo à esquerda.
        BufferedImage src = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
        int a = 0x110000, b = 0x002200, c = 0x000033, d = 0x444444;
        src.setRGB(0, 0, a); src.setRGB(2, 0, b); src.setRGB(0, 1, c); src.setRGB(2, 1, d);

        assertThat(cantos(NormalizadorFoto.orientar(src, 1))).containsExactly(a, b, c, d);
        assertThat(cantos(NormalizadorFoto.orientar(src, 2))).containsExactly(b, a, d, c);   // espelho
        assertThat(cantos(NormalizadorFoto.orientar(src, 3))).containsExactly(d, c, b, a);   // 180°
        assertThat(cantos(NormalizadorFoto.orientar(src, 4))).containsExactly(c, d, a, b);   // espelho vertical
        assertThat(cantos(NormalizadorFoto.orientar(src, 5))).containsExactly(a, c, b, d);   // transposta
        assertThat(cantos(NormalizadorFoto.orientar(src, 6))).containsExactly(c, a, d, b);   // 90° horário
        assertThat(cantos(NormalizadorFoto.orientar(src, 7))).containsExactly(d, b, c, a);   // transversa
        assertThat(cantos(NormalizadorFoto.orientar(src, 8))).containsExactly(b, d, a, c);   // 90° anti-horário
        assertThat(NormalizadorFoto.orientar(src, 6).getWidth()).isEqualTo(2);
    }

    @Test
    void fotoAntigaGravadaComEXIFEhLimpaAoSerPublicada(@TempDir Path pasta) throws Exception {
        Files.write(pasta.resolve("antiga.img"), fotoComGps);
        var armazenamento = new ArmazenamentoFotos(pasta.toString(), NormalizadorFoto.MAX_PIXELS_PADRAO);

        assertThat(metadados.ler(armazenamento.ler("antiga.img")).temLocal()).isFalse();

        var nova = armazenamento.salvar(fotoComGps);
        assertThat(nova.nome()).endsWith(".jpg");
        assertThat(metadados.ler(armazenamento.ler(nova.nome())).temLocal()).isFalse();
    }

    /** Topo esquerdo, topo direito, base esquerda, base direita. */
    private static int[] cantos(BufferedImage i) {
        int w = i.getWidth() - 1, h = i.getHeight() - 1;
        return new int[]{i.getRGB(0, 0) & 0xffffff, i.getRGB(w, 0) & 0xffffff, i.getRGB(0, h) & 0xffffff, i.getRGB(w, h) & 0xffffff};
    }

    private static byte[] ler(String recurso) {
        try (var in = NormalizadorFotoTest.class.getResourceAsStream(recurso)) {
            return in.readAllBytes();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
