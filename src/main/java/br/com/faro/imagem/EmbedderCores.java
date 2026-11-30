package br.com.faro.imagem;

import java.awt.image.BufferedImage;

/**
 * Embedder leve, sem rede neural: histograma suave de cores da paleta numa grade 3x3,
 * ponderado pelo primeiro plano, mais o histograma global. Serve para desenvolvimento e testes;
 * não distingue dois animais da mesma cor tão bem quanto um modelo como o CLIP.
 */
public class EmbedderCores implements Embedder {

    private static final int LADO = 96;
    private static final int GRADE = 3;

    @Override
    public double[] gerar(BufferedImage imagem) {
        ImagemPreparada img = ImagemPreparada.de(imagem, LADO);
        int p = PaletaPelagem.TAMANHO;
        double[] v = new double[(GRADE * GRADE + 1) * p];
        int n = img.lado;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int i = y * n + x;
                double[] suave = PaletaPelagem.atribuicaoSuave(img.lab[i]);
                int celula = (y * GRADE / n) * GRADE + (x * GRADE / n);
                for (int c = 0; c < p; c++) {
                    double w = img.peso[i] * suave[c];
                    v[celula * p + c] += w;
                    v[GRADE * GRADE * p + c] += 2 * w;   // global pesa mais: robusto a enquadramento
                }
            }
        }
        // raiz quadrada (Hellinger) e normalização L2
        double norma = 0;
        for (int i = 0; i < v.length; i++) {
            v[i] = Math.sqrt(v[i]);
            norma += v[i] * v[i];
        }
        norma = Math.sqrt(norma);
        for (int i = 0; i < v.length; i++) v[i] /= norma;
        return v;
    }

    @Override
    public String modelo() {
        return "cores-v1";
    }

    @Override
    public double pisoVisual() {
        return 0.5;
    }
}
