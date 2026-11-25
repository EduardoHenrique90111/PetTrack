package br.com.faro.imagem;

import java.util.List;

/** Cores de pelagem com o nome que o usuário vê. */
public final class PaletaPelagem {

    public record Cor(String nome, double[] lab) {}

    public static final List<Cor> CORES = List.of(
            cor("preto", 25, 22, 20),
            cor("cinza escuro", 75, 75, 78),
            cor("cinza", 140, 140, 140),
            cor("branco", 235, 232, 225),
            cor("creme", 225, 205, 165),
            cor("caramelo", 195, 140, 70),
            cor("laranja", 215, 120, 45),
            cor("marrom", 110, 70, 40),
            cor("chocolate", 70, 42, 28),
            cor("dourado", 215, 170, 90)
    );

    public static final int TAMANHO = CORES.size();

    private PaletaPelagem() {}

    private static Cor cor(String nome, int r, int g, int b) {
        return new Cor(nome, CorLab.deRgb(r, g, b));
    }

    /** Índice da cor da paleta mais próxima. */
    public static int maisProxima(double[] lab) {
        int melhor = 0;
        double menor = Double.MAX_VALUE;
        for (int i = 0; i < TAMANHO; i++) {
            double d = CorLab.distancia(lab, CORES.get(i).lab());
            if (d < menor) {
                menor = d;
                melhor = i;
            }
        }
        return melhor;
    }

    /** Atribuição suave: caramelo e dourado contam parecido. Soma 1. */
    public static double[] atribuicaoSuave(double[] lab) {
        double[] p = new double[TAMANHO];
        double soma = 0;
        for (int i = 0; i < TAMANHO; i++) {
            p[i] = Math.exp(-CorLab.distancia(lab, CORES.get(i).lab()) / 12.0);
            soma += p[i];
        }
        for (int i = 0; i < TAMANHO; i++) p[i] /= soma;
        return p;
    }
}
