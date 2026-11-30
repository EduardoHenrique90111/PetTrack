package br.com.faro.imagem;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static br.com.faro.FotosSinteticas.*;
import static org.assertj.core.api.Assertions.assertThat;

class EmbedderRemotoTest {

    private HttpServer servidor;

    @AfterEach
    void parar() {
        if (servidor != null) servidor.stop(0);
    }

    @Test
    void usaOVetorDoServicoDeVisaoNormalizado() throws Exception {
        AtomicReference<String> tipoRecebido = new AtomicReference<>();
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/embedding", ex -> {
            tipoRecebido.set(ex.getRequestHeaders().getFirst("Content-Type"));
            ex.getRequestBody().readAllBytes();
            byte[] r = "{\"vetor\":[3,4,0],\"piso\":0.5,\"modelo\":\"openclip-teste\"}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, r.length);
            ex.getResponseBody().write(r);
            ex.close();
        });
        servidor.start();
        var e = new EmbedderRemoto("http://127.0.0.1:" + servidor.getAddress().getPort() + "/", 0.5, new EmbedderCores());

        VetorAparencia v = e.gerarComModelo(animal(GRAMA, CARAMELO, null, 64, 64));
        assertThat(v.valores()).containsExactly(0.6, 0.8, 0.0);
        assertThat(v.modelo()).isEqualTo("openclip-teste");
        assertThat(tipoRecebido.get()).isEqualTo("image/jpeg");
    }

    @Test
    void servicoForaDoArUsaOEmbedderLocal() {
        var e = new EmbedderRemoto("http://127.0.0.1:9", 0.5, new EmbedderCores());
        VetorAparencia v = e.gerarComModelo(animal(GRAMA, CARAMELO, null, 64, 64));
        assertThat(v.valores()).hasSize(new EmbedderCores().gerar(animal(GRAMA, CARAMELO, null, 64, 64)).length);
        // Caiu para o local: o vetor sai marcado como local e não é comparado com vetores do serviço.
        assertThat(v.modelo()).isEqualTo("cores-v1");
    }
}
