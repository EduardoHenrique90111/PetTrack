package br.com.faro.match;

import br.com.faro.dominio.Relato;
import br.com.faro.dominio.Situacao;
import br.com.faro.dominio.TipoRelato;

public final class LocalPublico {
    private LocalPublico() {}

    public static boolean privado(Relato r) {
        // Quem está com o animal (ou não disse) pode ter marcado a própria casa: o ponto vira uma área.
        return r.getTipo() == TipoRelato.PERDIDO || r.getSituacao() == null || r.getSituacao() == Situacao.ESTOU_COM_ELE;
    }

    public static double[] ponto(Relato r) {
        return privado(r)
                ? Geo.centroDaCelula(r.getLatitude(), r.getLongitude(), Geo.CELULA_PRIVADA_METROS)
                : new double[]{r.getLatitude(), r.getLongitude()};
    }

    public static double distanciaKm(Relato a, Relato b) {
        double[] p = ponto(a), q = ponto(b);
        return Math.round(Geo.haversineKm(p[0], p[1], q[0], q[1]) * 10) / 10.0;
    }
}
