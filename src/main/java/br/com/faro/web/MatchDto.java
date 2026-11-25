package br.com.faro.web;

import br.com.faro.dominio.Match;
import br.com.faro.dominio.StatusMatch;

public record MatchDto(
        Long id,
        StatusMatch status,
        double score,
        double distanciaKm,
        Notas notas,
        RelatoPublico perdido,
        RelatoPublico encontrado) {

    public record Notas(double visual, double cor, double atributos, double proximidade, double tempo) {}

    public static MatchDto de(Match m) {
        return new MatchDto(m.getId(), m.getStatus(), m.getScore(), m.getDistanciaKm(),
                new Notas(m.getScoreVisual(), m.getScoreCor(), m.getScoreAtributos(), m.getScoreProximidade(), m.getScoreTempo()),
                RelatoPublico.de(m.getPerdido()), RelatoPublico.de(m.getEncontrado()));
    }
}
