package br.com.faro.imagem;

import java.util.List;

public record CaracteristicasPelagem(List<CorProporcao> coresDominantes, double[] assinaturaCor, String padrao) {
    public record CorProporcao(String cor, double proporcao) {}

    public List<String> coresPrincipais() {
        return coresDominantes.stream().filter(c -> c.proporcao() >= 0.15).map(CorProporcao::cor).toList();
    }

    public static double similaridadeCor(double[] a, double[] b) {
        if (a == null || b == null) return 0.5;
        double s = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) s += Math.min(a[i], b[i]);
        return s;
    }
}
