package br.com.faro.imagem;

import java.util.List;

/**
 * Características visuais extraídas de uma foto.
 *
 * @param coresDominantes cores nomeadas e sua proporção, maior primeiro
 * @param assinaturaCor   histograma suave sobre a paleta, soma 1
 * @param padrao          "sólido", "bicolor", "tricolor" ou "malhado"
 */
public record CaracteristicasPelagem(List<CorProporcao> coresDominantes, double[] assinaturaCor, String padrao) {

    public record CorProporcao(String cor, double proporcao) {}

    /** Cores com pelo menos 15% da pelagem. */
    public List<String> coresPrincipais() {
        return coresDominantes.stream().filter(c -> c.proporcao() >= 0.15).map(CorProporcao::cor).toList();
    }

    /** Interseção de histogramas, 0..1. */
    public static double similaridadeCor(double[] a, double[] b) {
        if (a == null || b == null) return 0.5;
        double s = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) s += Math.min(a[i], b[i]);
        return s;
    }
}
