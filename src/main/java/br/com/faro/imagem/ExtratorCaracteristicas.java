package br.com.faro.imagem;

import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.util.*;

/**
 * Extrai cores dominantes da pelagem, assinatura de cor e padrão, sem rede neural.
 * Porta para Java do protótipo em Python (match-prototipo/faro_match/features.py).
 */
@Component
public class ExtratorCaracteristicas {

    private static final int LADO = 128;
    private static final int K = 5;

    public CaracteristicasPelagem extrair(BufferedImage imagem) {
        return extrair(ImagemPreparada.de(imagem, LADO));
    }

    public CaracteristicasPelagem extrair(ImagemPreparada img) {
        int n = img.lado;
        KMeans.Resultado km = KMeans.agrupar(img.lab, img.peso, K, 20, 0);
        double pesoTotal = Arrays.stream(img.peso).sum();
        double[] fatia = new double[km.centros().length];
        for (int i = 0; i < img.peso.length; i++) fatia[km.rotulos()[i]] += img.peso[i];
        for (int j = 0; j < fatia.length; j++) fatia[j] /= pesoTotal;

        Map<String, Double> nomeadas = new LinkedHashMap<>();
        double[] assinatura = new double[PaletaPelagem.TAMANHO];
        for (int j = 0; j < km.centros().length; j++) {
            String nome = PaletaPelagem.CORES.get(PaletaPelagem.maisProxima(km.centros()[j])).nome();
            nomeadas.merge(nome, fatia[j], Double::sum);
            double[] suave = PaletaPelagem.atribuicaoSuave(km.centros()[j]);
            for (int i = 0; i < assinatura.length; i++) assinatura[i] += fatia[j] * suave[i];
        }
        double soma = Arrays.stream(assinatura).sum();
        for (int i = 0; i < assinatura.length; i++) assinatura[i] /= soma;

        List<CaracteristicasPelagem.CorProporcao> dominantes = nomeadas.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .map(e -> new CaracteristicasPelagem.CorProporcao(e.getKey(), Math.round(e.getValue() * 1000) / 1000.0))
                .toList();

        long significativas = dominantes.stream().filter(c -> c.proporcao() >= 0.15).count();
        double trocas = fragmentacao(km.rotulos(), n);
        String padrao;
        if (significativas <= 1) padrao = "sólido";
        else if (trocas > 0.35) padrao = "malhado";   // rajado, tigrado, manchas pequenas
        else if (significativas == 2) padrao = "bicolor";
        else padrao = "tricolor";

        return new CaracteristicasPelagem(dominantes, assinatura, padrao);
    }

    /** Proporção de pixels vizinhos com rótulos diferentes (vertical + horizontal). */
    static double fragmentacao(int[] rotulos, int n) {
        int vert = 0, horiz = 0;
        for (int y = 0; y < n - 1; y++)
            for (int x = 0; x < n; x++)
                if (rotulos[y * n + x] != rotulos[(y + 1) * n + x]) vert++;
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n - 1; x++)
                if (rotulos[y * n + x] != rotulos[y * n + x + 1]) horiz++;
        double total = (double) (n - 1) * n;
        return vert / total + horiz / total;
    }
}
