package br.com.faro.match;

/** Um candidato ranqueado, com a nota de cada componente (0..1). */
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
