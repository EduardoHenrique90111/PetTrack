package br.com.faro.match;

import br.com.faro.dominio.Relato;
import br.com.faro.dominio.Situacao;
import br.com.faro.dominio.TipoRelato;

/**
 * O que pode ser mostrado do local de um relato. O ponto exato só é usado por dentro, para o
 * filtro de raio e a nota de proximidade.
 */
public final class LocalPublico {

    private LocalPublico() {}

    /**
     * O local do pet perdido costuma ser a casa do tutor, e o de quem "está com ele", a casa de quem
     * acolheu: os dois viram o centro de uma célula de cerca de 500 m. Um avistamento na rua ou um
     * abrigo fica no ponto exato, que ajuda a procurar.
     */
    public static boolean privado(Relato r) {
        return r.getTipo() == TipoRelato.PERDIDO || r.getSituacao() == Situacao.ESTOU_COM_ELE;
    }

    public static double[] ponto(Relato r) {
        return privado(r)
                ? Geo.centroDaCelula(r.getLatitude(), r.getLongitude(), Geo.CELULA_PRIVADA_METROS)
                : new double[]{r.getLatitude(), r.getLongitude()};
    }

    /**
     * Distância entre os pontos públicos, em passos de 0,1 km. A distância exata, com metros,
     * permitiria achar o endereço cruzando vários avistamentos.
     */
    public static double distanciaKm(Relato a, Relato b) {
        double[] p = ponto(a), q = ponto(b);
        return Math.round(Geo.haversineKm(p[0], p[1], q[0], q[1]) * 10) / 10.0;
    }
}
