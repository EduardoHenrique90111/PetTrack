package br.com.faro.match;

import br.com.faro.dominio.Especie;
import br.com.faro.dominio.Porte;
import br.com.faro.dominio.TipoRelato;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MotorMatchTest {

    private static final Instant SUMICO = Instant.parse("2026-11-20T15:00:00Z");
    private static final double[] CARAMELO = {0, 0, 0, 0, 0.1, 0.8, 0.1, 0, 0, 0};
    private static final double[] PRETO_BRANCO = {0.5, 0, 0, 0.5, 0, 0, 0, 0, 0, 0};
    private static final double[] VET_A = {1, 0, 0};
    private static final double[] VET_PARECIDO = {0.95, 0.31, 0};
    private static final double[] VET_OUTRO = {0, 0, 1};

    private final MotorMatch motor = new MotorMatch(ConfigMatch.padrao(), 0.5);

    private static PerfilRelato perdido() {
        return new PerfilRelato(1L, TipoRelato.PERDIDO, Especie.CACHORRO, Porte.MEDIO, -23.5503, -46.6339, 10,
                SUMICO, List.of("caramelo"), "sólido", CARAMELO, VET_A, "teste");
    }

    private static PerfilRelato encontrado(long id, Especie esp, double lat, double lon, Duration depois,
                                           double[] cor, double[] vet, String padrao, List<String> cores) {
        return new PerfilRelato(id, TipoRelato.ENCONTRADO, esp, Porte.MEDIO, lat, lon, 10,
                SUMICO.plus(depois), cores, padrao, cor, vet, "teste");
    }

    @Test
    void parecidoEPertoViraAviso() {
        var e = encontrado(2L, Especie.CACHORRO, -23.56, -46.64, Duration.ofHours(6), CARAMELO, VET_PARECIDO,
                "sólido", List.of("caramelo"));
        List<ResultadoMatch> r = motor.buscar(perdido(), List.of(e));
        assertThat(r).hasSize(1);
        assertThat(r.get(0).notificar()).isTrue();
        assertThat(r.get(0).score()).isGreaterThan(0.8);
    }

    @Test
    void filtrosDurosDescartam() {
        var outraEspecie = encontrado(3L, Especie.GATO, -23.56, -46.64, Duration.ofHours(6), CARAMELO, VET_A, "sólido", List.of("caramelo"));
        var longe = encontrado(4L, Especie.CACHORRO, -23.70, -46.64, Duration.ofHours(6), CARAMELO, VET_A, "sólido", List.of("caramelo"));
        var antes = encontrado(5L, Especie.CACHORRO, -23.56, -46.64, Duration.ofDays(-3), CARAMELO, VET_A, "sólido", List.of("caramelo"));
        var tarde = encontrado(6L, Especie.CACHORRO, -23.56, -46.64, Duration.ofDays(61), CARAMELO, VET_A, "sólido", List.of("caramelo"));
        assertThat(motor.buscar(perdido(), List.of(outraEspecie, longe, antes, tarde))).isEmpty();
    }

    @Test
    void especieDesconhecidaCombinaComQualquerUma() {
        var e = encontrado(7L, Especie.DESCONHECIDO, -23.56, -46.64, Duration.ofHours(6), CARAMELO, VET_A, "sólido", List.of("caramelo"));
        assertThat(motor.buscar(perdido(), List.of(e))).hasSize(1);
    }

    @Test
    void animalDiferenteNaoApareceEOsParecidosVemPrimeiro() {
        var diferente = encontrado(8L, Especie.CACHORRO, -23.551, -46.634, Duration.ofHours(1), PRETO_BRANCO, VET_OUTRO,
                "bicolor", List.of("preto", "branco"));
        var parecidoLonge = encontrado(9L, Especie.CACHORRO, -23.60, -46.66, Duration.ofDays(2), CARAMELO, VET_PARECIDO,
                "sólido", List.of("caramelo"));
        var igualPerto = encontrado(10L, Especie.CACHORRO, -23.552, -46.635, Duration.ofHours(2), CARAMELO, VET_A,
                "sólido", List.of("caramelo"));
        List<ResultadoMatch> r = motor.buscar(perdido(), List.of(diferente, parecidoLonge, igualPerto));
        assertThat(r).extracting(m -> m.candidato().id()).containsExactly(10L, 9L);
    }

    @Test
    void funcionaNosDoisSentidos() {
        var e = encontrado(2L, Especie.CACHORRO, -23.56, -46.64, Duration.ofHours(6), CARAMELO, VET_PARECIDO,
                "sólido", List.of("caramelo"));
        assertThat(motor.buscar(e, List.of(perdido()))).extracting(m -> m.candidato().id()).containsExactly(1L);
    }

    @Test
    void portesVizinhosContamParcialmente() {
        var a = perdido();
        var b = new PerfilRelato(2L, TipoRelato.ENCONTRADO, Especie.CACHORRO, Porte.GRANDE, 0, 0, 10, SUMICO,
                List.of("caramelo"), "sólido", CARAMELO, VET_A, "teste");
        assertThat(MotorMatch.notaAtributos(a, b)).isCloseTo(0.8, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void vetoresDeModelosDiferentesNaoContamComoAparenciaZero() {
        // Mesmo animal, mas o encontrado foi processado por outro modelo (ex.: o serviço de visão caiu).
        var mesmoModelo = encontrado(2L, Especie.CACHORRO, -23.56, -46.64, Duration.ofHours(6), CARAMELO, VET_A,
                "sólido", List.of("caramelo"));
        var outroModelo = new PerfilRelato(3L, TipoRelato.ENCONTRADO, Especie.CACHORRO, Porte.MEDIO, -23.56, -46.64, 10,
                SUMICO.plus(Duration.ofHours(6)), List.of("caramelo"), "sólido", CARAMELO, VET_OUTRO, "outro-modelo");

        var r = motor.buscar(perdido(), List.of(mesmoModelo, outroModelo));

        assertThat(r).hasSize(2);
        var semAparencia = r.stream().filter(x -> x.candidato().id() == 3L).findFirst().orElseThrow();
        assertThat(semAparencia.visual()).isZero();
        // Sem a reescala, o vetor ortogonal derrubaria a nota abaixo do limiar de aviso.
        assertThat(semAparencia.score()).isGreaterThan(ConfigMatch.padrao().limiarAviso());
    }
}
