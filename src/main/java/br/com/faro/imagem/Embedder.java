package br.com.faro.imagem;

import java.awt.image.BufferedImage;

public interface Embedder {
    double[] gerar(BufferedImage imagem);

    String modelo();

    default VetorAparencia gerarComModelo(BufferedImage imagem) {
        return new VetorAparencia(modelo(), gerar(imagem));
    }

    double pisoVisual();

    static double cosseno(double[] a, double[] b) {
        if (a == null || b == null || a.length != b.length) return 0;
        double s = 0;
        for (int i = 0; i < a.length; i++) s += a[i] * b[i];
        return s;
    }
}
