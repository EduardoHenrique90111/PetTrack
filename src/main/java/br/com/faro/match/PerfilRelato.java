package br.com.faro.match;

import br.com.faro.dominio.Especie;
import br.com.faro.dominio.Porte;
import br.com.faro.dominio.Relato;
import br.com.faro.dominio.TipoRelato;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** O que o motor de match precisa saber de um relato, sem depender do banco. */
public record PerfilRelato(
        Long id,
        TipoRelato tipo,
        Especie especie,
        Porte porte,
        double latitude,
        double longitude,
        double raioKm,
        Instant vistoEm,
        List<String> coresPrincipais,
        String padrao,
        double[] assinaturaCor,
        double[] embedding,
        String modeloEmbedding) {

    /** A aparência só se compara entre vetores do mesmo modelo e do mesmo tamanho. */
    public boolean aparenciaComparavelCom(PerfilRelato outro) {
        return embedding != null && outro.embedding != null && embedding.length == outro.embedding.length
                && java.util.Objects.equals(modeloEmbedding, outro.modeloEmbedding);
    }

    public static PerfilRelato de(Relato r) {
        List<String> cores = r.getCoresPrincipais() == null || r.getCoresPrincipais().isBlank()
                ? List.of() : Arrays.asList(r.getCoresPrincipais().split(","));
        return new PerfilRelato(r.getId(), r.getTipo(), r.getEspecie(), r.getPorte(), r.getLatitude(),
                r.getLongitude(), r.getRaioKm(), r.getVistoEm(), cores, r.getPadrao(),
                r.getAssinaturaCor(), r.getEmbedding(), r.getModeloEmbedding());
    }
}
