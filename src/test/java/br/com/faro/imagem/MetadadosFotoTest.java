package br.com.faro.imagem;

import org.junit.jupiter.api.Test;

import static br.com.faro.FotosSinteticas.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MetadadosFotoTest {

    private final MetadadosFoto metadados = new MetadadosFoto();

    @Test
    void leGpsDoExif() throws Exception {
        byte[] foto = getClass().getResourceAsStream("/foto-com-gps.jpg").readAllBytes();
        MetadadosFoto.Dados d = metadados.ler(foto);
        assertThat(d.temLocal()).isTrue();
        assertThat(d.latitude()).isCloseTo(-23.5503, within(0.0005));
        assertThat(d.longitude()).isCloseTo(-46.6339, within(0.0005));
    }

    @Test
    void fotoSemExifNaoTemLocal() {
        MetadadosFoto.Dados d = metadados.ler(png(animal(GRAMA, CARAMELO, null, 100, 100)));
        assertThat(d.temLocal()).isFalse();
    }

    @Test
    void lixoNaoQuebra() {
        assertThat(metadados.ler("não é foto".getBytes()).temLocal()).isFalse();
    }
}
