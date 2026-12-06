package br.com.faro.web;

import br.com.faro.dominio.*;
import br.com.faro.match.LocalPublico;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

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
        String fotoUrl,
        boolean meu) {
    public static RelatoPublico de(Relato r) {
        return de(r, null);
    }

    public static RelatoPublico de(Relato r, Usuario quem) {
        boolean aproximar = LocalPublico.privado(r);
        double[] p = LocalPublico.ponto(r);
        List<String> cores = r.getCoresPrincipais() == null || r.getCoresPrincipais().isBlank()
                ? List.of() : Arrays.asList(r.getCoresPrincipais().split(","));
        return new RelatoPublico(r.getId(), r.getTipo(), r.getEspecie(), r.getPorte(), r.getSituacao(),
                r.getStatus(), r.getNomePet(), r.getDescricao(), arred(p[0]), arred(p[1]), aproximar,
                r.getRaioKm(), r.getVistoEm(), cores, r.getPadrao(), "/api/relatos/" + r.getId() + "/foto",
                r.pertenceA(quem));
    }

    private static double arred(double v) {
        return Math.round(v * 1e5) / 1e5;
    }
}
