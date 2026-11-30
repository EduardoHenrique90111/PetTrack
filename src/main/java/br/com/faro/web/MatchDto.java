package br.com.faro.web;

import br.com.faro.dominio.Match;
import br.com.faro.dominio.StatusMatch;
import br.com.faro.match.ConfigMatch;
import br.com.faro.match.LocalPublico;
import br.com.faro.match.NivelSemelhanca;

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
