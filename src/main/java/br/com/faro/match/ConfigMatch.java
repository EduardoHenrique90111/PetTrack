package br.com.faro.match;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "faro.match")
public record ConfigMatch(
        double pesoVisual,
        double pesoCor,
        double pesoAtributos,
        double pesoProximidade,
        double pesoTempo,
        double limiarLista,
        double limiarAviso,
        double limiarMuitoParecido,
        double raioPadraoKm,
        int janelaDias,
        int maxResultados) {
    public static ConfigMatch padrao() {
        return new ConfigMatch(0.40, 0.25, 0.15, 0.15, 0.05, 0.45, 0.62, 0.75, 10.0, 60, 10);
    }
}
