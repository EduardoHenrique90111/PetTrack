package br.com.faro.imagem;

import java.awt.image.BufferedImage;

/**
 * Gera um vetor de aparência normalizado (norma 1), comparado por cosseno.
 * Em produção, troque por um serviço de visão (OpenCLIP/DINOv2) chamado via HTTP.
 */
public interface Embedder {

    double[] gerar(BufferedImage imagem);

    /** Nome do modelo, gravado junto com cada vetor (ex.: "cores-v1"). */
    String modelo();

    /** Vetor com o nome do modelo que de fato o gerou (um serviço remoto pode cair para o local). */
    default VetorAparencia gerarComModelo(BufferedImage imagem) {
        return new VetorAparencia(modelo(), gerar(imagem));
    }

    /** Cosseno abaixo do qual a aparência conta zero (fotos de animais quaisquer já são parecidas). */
    double pisoVisual();

    static double cosseno(double[] a, double[] b) {
        if (a == null || b == null || a.length != b.length) return 0;
        double s = 0;
        for (int i = 0; i < a.length; i++) s += a[i] * b[i];
        return s;
    }
}
