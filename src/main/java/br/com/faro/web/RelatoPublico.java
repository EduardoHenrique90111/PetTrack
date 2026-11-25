package br.com.faro.web;

import br.com.faro.dominio.*;
import br.com.faro.match.Geo;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * Visão pública de um relato: sem contato e, para pets perdidos, com o local deslocado em até
 * 300 m para não expor a casa do tutor.
 */
public record RelatoPublico(
        Long id,
        TipoRelato tipo,
        Especie especie,
        Porte porte,
        Situacao situacao,
        StatusRelato status,
        String nomePet,
        String descricao,
        double latitude,
        double longitude,
        boolean localAproximado,
        double raioKm,
        Instant vistoEm,
        List<String> cores,
        String padrao,
        String fotoUrl) {

    static final double DESLOCAMENTO_METROS = 300;

    public static RelatoPublico de(Relato r) {
        boolean aproximar = r.getTipo() == TipoRelato.PERDIDO;
        double[] p = aproximar
                ? Geo.aproximar(r.getLatitude(), r.getLongitude(), r.getId(), DESLOCAMENTO_METROS)
                : new double[]{r.getLatitude(), r.getLongitude()};
        List<String> cores = r.getCoresPrincipais() == null || r.getCoresPrincipais().isBlank()
                ? List.of() : Arrays.asList(r.getCoresPrincipais().split(","));
        return new RelatoPublico(r.getId(), r.getTipo(), r.getEspecie(), r.getPorte(), r.getSituacao(),
                r.getStatus(), r.getNomePet(), r.getDescricao(), arred(p[0]), arred(p[1]), aproximar,
                r.getRaioKm(), r.getVistoEm(), cores, r.getPadrao(), "/api/relatos/" + r.getId() + "/foto");
    }

    private static double arred(double v) {
        return Math.round(v * 1e5) / 1e5;
    }
}
