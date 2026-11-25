package br.com.faro.imagem;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Foto recortada no quadrado central, redimensionada, com Lab por pixel e peso de "ser o animal". */
public final class ImagemPreparada {

    public final int lado;
    public final double[][] lab;   // [pixel][L,a,b], pixel = y * lado + x
    public final double[] peso;    // peso por pixel de pertencer ao animal

    private ImagemPreparada(int lado, double[][] lab, double[] peso) {
        this.lado = lado;
        this.lab = lab;
        this.peso = peso;
    }

    public static ImagemPreparada de(BufferedImage original, int lado) {
        BufferedImage img = recortarERedimensionar(original, lado);
        double[][] lab = new double[lado * lado][];
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                int rgb = img.getRGB(x, y);
                lab[y * lado + x] = CorLab.deRgb((rgb >> 16) & 0xff, (rgb >> 8) & 0xff, rgb & 0xff);
            }
        }
        return new ImagemPreparada(lado, lab, pesosPrimeiroPlano(lab, lado));
    }

    static BufferedImage recortarERedimensionar(BufferedImage src, int lado) {
        int w = src.getWidth(), h = src.getHeight(), s = Math.min(w, h);
        BufferedImage out = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, lado, lado, (w - s) / 2, (h - s) / 2, (w + s) / 2, (h + s) / 2, null);
        g.dispose();
        return out;
    }

    /**
     * SUPOSIÇÃO: sem segmentador, as bordas da foto são fundo. Pixels com cor parecida com a borda
     * perdem peso e o centro ganha peso. Em produção, use a máscara de um segmentador (YOLO + SAM).
     */
    static double[] pesosPrimeiroPlano(double[][] lab, int n) {
        int b = Math.max(2, n / 16);
        int qtdBorda = 0;
        double[][] borda = new double[4 * b * n][];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (y < b || y >= n - b || x < b || x >= n - b) {
                    if (qtdBorda < borda.length) borda[qtdBorda++] = lab[y * n + x];
                }
            }
        }
        double[][] pontosBorda = java.util.Arrays.copyOf(borda, qtdBorda);
        double[] uns = new double[qtdBorda];
        java.util.Arrays.fill(uns, 1.0);
        double[][] fundo = KMeans.agrupar(pontosBorda, uns, 3, 20, 0).centros();

        double[] peso = new double[n * n];
        double sigma = 0.35;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double[] p = lab[y * n + x];
                double d = Double.MAX_VALUE;
                for (double[] c : fundo) d = Math.min(d, CorLab.distancia(p, c));
                double naoFundo = 1.0 / (1.0 + Math.exp(-(d - 18) / 4));   // ΔE > ~18 do fundo
                double cx = (double) x / (n - 1) - 0.5, cy = (double) y / (n - 1) - 0.5;
                double centro = Math.exp(-(cx * cx + cy * cy) / (2 * sigma * sigma));
                peso[y * n + x] = naoFundo * centro + 1e-6;
            }
        }
        return peso;
    }
}
