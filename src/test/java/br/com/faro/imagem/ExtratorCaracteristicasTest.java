package br.com.faro.imagem;

import org.junit.jupiter.api.Test;

import static br.com.faro.FotosSinteticas.*;
import static org.assertj.core.api.Assertions.assertThat;

class ExtratorCaracteristicasTest {

    private final ExtratorCaracteristicas extrator = new ExtratorCaracteristicas();
    private final EmbedderCores embedder = new EmbedderCores();

    @Test
    void cachorroCarameloSobreGramaEhCarameloSolido() {
        CaracteristicasPelagem c = extrator.extrair(animal(GRAMA, CARAMELO, null, 640, 480));
        assertThat(c.coresPrincipais()).contains("caramelo");
        assertThat(c.padrao()).isEqualTo("sólido");
    }

    @Test
    void animalPretoEBrancoEhBicolor() {
        CaracteristicasPelagem c = extrator.extrair(animal(GRAMA, PRETO, BRANCO, 600, 600));
        assertThat(c.coresPrincipais()).contains("preto", "branco");
        assertThat(c.padrao()).isEqualTo("bicolor");
    }

    @Test
    void mesmoAnimalEmFundosDiferentesEhMaisParecidoQueOutroAnimal() {
        double[] a = embedder.gerar(animal(GRAMA, CARAMELO, null, 640, 480));
        double[] b = embedder.gerar(animal(CALCADA, CARAMELO, null, 480, 640));
        double[] outro = embedder.gerar(animal(GRAMA, PRETO, BRANCO, 640, 480));

        assertThat(Embedder.cosseno(a, b)).isGreaterThan(Embedder.cosseno(a, outro));
        CaracteristicasPelagem ca = extrator.extrair(animal(GRAMA, CARAMELO, null, 640, 480));
        CaracteristicasPelagem cb = extrator.extrair(animal(CALCADA, CARAMELO, null, 480, 640));
        CaracteristicasPelagem co = extrator.extrair(animal(GRAMA, PRETO, BRANCO, 640, 480));
        assertThat(CaracteristicasPelagem.similaridadeCor(ca.assinaturaCor(), cb.assinaturaCor()))
                .isGreaterThan(CaracteristicasPelagem.similaridadeCor(ca.assinaturaCor(), co.assinaturaCor()));
    }

    @Test
    void embeddingTemNormaUm() {
        double[] v = embedder.gerar(animal(GRAMA, CARAMELO, null, 300, 300));
        assertThat(Embedder.cosseno(v, v)).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
    }
}
