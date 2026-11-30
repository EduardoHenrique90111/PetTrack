package br.com.faro.imagem;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * US02: usa uma biblioteca de visão computacional (OpenCLIP, no serviço Python da pasta
 * {@code visao/}) para gerar o vetor de aparência. O serviço recebe a foto em JPEG em
 * {@code POST /embedding} e devolve {@code {"vetor": [...], "piso": 0.5}}.
 * Se o serviço cair, usa o embedder local de cores para o cadastro não falhar.
 */
public class EmbedderRemoto implements Embedder {

    private static final Logger log = LoggerFactory.getLogger(EmbedderRemoto.class);

    private final URI endpoint;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper();
    private final Embedder reserva;
    private final double piso;

    public EmbedderRemoto(String urlBase, double piso, Embedder reserva) {
        this.endpoint = URI.create(urlBase.replaceAll("/+$", "") + "/embedding");
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        this.piso = piso;
        this.reserva = reserva;
    }

    @Override
    public double[] gerar(BufferedImage imagem) {
        return gerarComModelo(imagem).valores();
    }

    /** Modelo informado pelo serviço; "remoto" se ele não disser. */
    @Override
    public String modelo() {
        return "remoto";
    }

    /**
     * Pede o vetor ao serviço. Se ele cair, usa o embedder local e devolve o nome do modelo local,
     * para o vetor não ser comparado com vetores do serviço.
     */
    @Override
    public VetorAparencia gerarComModelo(BufferedImage imagem) {
        try {
            ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
            BufferedImage rgb = new BufferedImage(imagem.getWidth(), imagem.getHeight(), BufferedImage.TYPE_INT_RGB);
            rgb.getGraphics().drawImage(imagem, 0, 0, null);
            ImageIO.write(rgb, "jpg", jpeg);
            HttpRequest req = HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "image/jpeg")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(jpeg.toByteArray()))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) throw new IllegalStateException("HTTP " + resp.statusCode());
            JsonNode corpo = json.readTree(resp.body());
            JsonNode vetor = corpo.get("vetor");
            double[] v = new double[vetor.size()];
            double norma = 0;
            for (int i = 0; i < v.length; i++) {
                v[i] = vetor.get(i).asDouble();
                norma += v[i] * v[i];
            }
            norma = Math.sqrt(norma);
            for (int i = 0; i < v.length; i++) v[i] /= norma;
            String modelo = corpo.hasNonNull("modelo") ? corpo.get("modelo").asText() : modelo();
            return new VetorAparencia(modelo, v);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("Serviço de visão indisponível ({}); usando o embedder local de cores", e.getMessage());
            return reserva.gerarComModelo(imagem);
        }
    }

    @Override
    public double pisoVisual() {
        return piso;
    }
}
