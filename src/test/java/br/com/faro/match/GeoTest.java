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
    void localPublicoEhOCentroDaCelulaEFicaAteUns350Metros() {
        java.util.Random r = new java.util.Random(42);
        for (int i = 0; i < 500; i++) {
            double lat = -33 + r.nextDouble() * 38, lon = -73 + r.nextDouble() * 39;   // Brasil, mais ou menos
            double[] c = Geo.centroDaCelula(lat, lon, 500);
            assertThat(Geo.haversineKm(lat, lon, c[0], c[1]) * 1000).isLessThan(360.0);
            assertThat(Geo.centroDaCelula(lat, lon, 500)).containsExactly(c);
        }
    }

    @Test
    void doisEnderecosNaMesmaCelulaPublicamOMesmoPonto() {
        // Separados por ~60 m: o ponto público é igual, então não dá para voltar ao endereço.
        double[] a = Geo.centroDaCelula(-23.55120, -46.63200, 500);
        double[] b = Geo.centroDaCelula(-23.55160, -46.63250, 500);
        assertThat(a).containsExactly(b);
        assertThat(Geo.centroDaCelula(a[0], a[1], 500)).containsExactly(a);
    }
}
