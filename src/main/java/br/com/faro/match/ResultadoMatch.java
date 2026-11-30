package br.com.faro.match;

public record ResultadoMatch(
        PerfilRelato candidato,
        double score,
        double distanciaKm,
        double visual,
        double cor,
        double atributos,
        double proximidade,
        double tempo,
        boolean notificar) {}
