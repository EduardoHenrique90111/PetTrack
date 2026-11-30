package br.com.faro.web;

import br.com.faro.dominio.Match;
import br.com.faro.dominio.StatusMatch;
import br.com.faro.match.ConfigMatch;
import br.com.faro.match.LocalPublico;
import br.com.faro.match.NivelSemelhanca;

/**
 * Um match como as telas o recebem. As telas mostram {@code nivel} e {@code nivelTexto}; {@code score}
 * e {@code notas} são notas internas ainda não calibradas e não devem aparecer como porcentagem.
 * {@code distanciaKm} é medida entre os pontos públicos, em passos de 0,1 km.
 */
public record MatchDto(
        Long id,
        StatusMatch status,
        NivelSemelhanca nivel,
        String nivelTexto,
        double score,
        double distanciaKm,
        Notas notas,
        RelatoPublico perdido,
        RelatoPublico encontrado) {

    public record Notas(double visual, double cor, double atributos, double proximidade, double tempo) {}

    public static MatchDto de(Match m, ConfigMatch cfg) {
        NivelSemelhanca nivel = NivelSemelhanca.de(m.getScore(), cfg);
        return new MatchDto(m.getId(), m.getStatus(), nivel, nivel.texto(), m.getScore(),
                LocalPublico.distanciaKm(m.getPerdido(), m.getEncontrado()),
                new Notas(m.getScoreVisual(), m.getScoreCor(), m.getScoreAtributos(), m.getScoreProximidade(), m.getScoreTempo()),
                RelatoPublico.de(m.getPerdido()), RelatoPublico.de(m.getEncontrado()));
    }
}
