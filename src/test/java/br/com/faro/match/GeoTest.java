package br.com.faro.match;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GeoTest {

    @Test
    void distanciaEntrePracaDaSeEAvenidaPaulista() {
        // Praça da Sé -> MASP: cerca de 2,6 km em linha reta
        double d = Geo.haversineKm(-23.5503, -46.6339, -23.5614, -46.6559);
        assertThat(d).isCloseTo(2.6, within(0.4));
    }

    @Test
    void caixaContemOCirculo() {
        Geo.Caixa c = Geo.caixa(-23.55, -46.63, 10);
        assertThat(Geo.haversineKm(-23.55, -46.63, c.latMax(), -46.63)).isCloseTo(10, within(0.01));
        assertThat(Geo.haversineKm(-23.55, -46.63, -23.55, c.lonMax())).isCloseTo(10, within(0.05));
    }

    @Test
    void proximidadeCaiComADistancia() {
        assertThat(Geo.notaProximidade(0, 10)).isEqualTo(1.0);
        assertThat(Geo.notaProximidade(1, 10)).isCloseTo(0.97, within(0.01));
        assertThat(Geo.notaProximidade(5, 10)).isCloseTo(0.47, within(0.01));
        assertThat(Geo.notaProximidade(10, 10)).isZero();
    }

    @Test
    void localAproximadoFicaAte300MetrosEEhEstavel() {
        for (long id = 1; id <= 200; id++) {
            double[] p = Geo.aproximar(-23.55, -46.63, id, 300);
            double m = Geo.haversineKm(-23.55, -46.63, p[0], p[1]) * 1000;
            assertThat(m).isBetween(100.0, 301.0);
            assertThat(Geo.aproximar(-23.55, -46.63, id, 300)).containsExactly(p);
        }
    }
}
