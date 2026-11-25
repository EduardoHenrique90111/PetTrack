package br.com.faro.imagem;

import java.util.Random;

/** K-means ponderado e determinístico (semente fixa) sobre pontos Lab. */
public final class KMeans {

    public record Resultado(double[][] centros, int[] rotulos) {}

    private KMeans() {}

    public static Resultado agrupar(double[][] pontos, double[] pesos, int k, int iteracoes, long semente) {
        int n = pontos.length;
        k = Math.min(k, n);
        Random rnd = new Random(semente);
        double[][] centros = new double[k][];
        double[] w = pesos.clone();
        for (int j = 0; j < k; j++) {          // sorteio ponderado sem reposição
            double total = 0;
            for (double v : w) total += v;
            double alvo = rnd.nextDouble() * total, acc = 0;
            int escolhido = n - 1;
            for (int i = 0; i < n; i++) {
                acc += w[i];
                if (acc >= alvo && w[i] > 0) {
                    escolhido = i;
                    break;
                }
            }
            centros[j] = pontos[escolhido].clone();
            w[escolhido] = 0;
        }

        int[] rotulos = new int[n];
        for (int it = 0; it < iteracoes; it++) {
            for (int i = 0; i < n; i++) {
                int melhor = 0;
                double menor = Double.MAX_VALUE;
                for (int j = 0; j < k; j++) {
                    double d = CorLab.distancia(pontos[i], centros[j]);
                    if (d < menor) {
                        menor = d;
                        melhor = j;
                    }
                }
                rotulos[i] = melhor;
            }
            double[][] soma = new double[k][3];
            double[] somaPeso = new double[k];
            for (int i = 0; i < n; i++) {
                int j = rotulos[i];
                for (int c = 0; c < 3; c++) soma[j][c] += pesos[i] * pontos[i][c];
                somaPeso[j] += pesos[i];
            }
            for (int j = 0; j < k; j++) {
                if (somaPeso[j] > 0) {
                    for (int c = 0; c < 3; c++) centros[j][c] = soma[j][c] / somaPeso[j];
                }
            }
        }
        return new Resultado(centros, rotulos);
    }
}
