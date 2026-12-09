package br.com.faro.geo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Testa a busca de endereços contra um servidor falso que imita Nominatim, Photon e ViaCEP. */
class ServicoEnderecoTest {
    private HttpServer servidor;
    private final List<String> pedidos = new CopyOnWriteArrayList<>();
    private final List<String> agentes = new CopyOnWriteArrayList<>();
    private ServicoEndereco servico;

    private static final String RUA_COM_NUMERO = """
            [{"lat":"-29.9177","lon":"-51.1794","name":"","addresstype":"place","category":"place",
              "boundingbox":["-29.9178","-29.9176","-51.1795","-51.1793"],
              "address":{"house_number":"2288","road":"Rua Victor Barreto","suburb":"Centro","city":"Canoas",
                         "state":"Rio Grande do Sul","ISO3166-2-lvl4":"BR-RS","postcode":"92010-000"}}]""";
    private static final String SO_RUA = """
            [{"lat":"-29.9180","lon":"-51.1800","name":"Rua Victor Barreto","addresstype":"road","category":"highway",
              "boundingbox":["-29.93","-29.91","-51.19","-51.17"],
              "address":{"road":"Rua Victor Barreto","suburb":"Centro","city":"Canoas","ISO3166-2-lvl4":"BR-RS"}}]""";
    private static final String PHOTON = """
            {"features":[
              {"geometry":{"coordinates":[-51.1768,-29.9195]},
               "properties":{"name":"Universidade La Salle","street":"Avenida Victor Barreto","housenumber":"2288",
                 "district":"Centro","city":"Canoas","state":"Rio Grande do Sul","countrycode":"BR",
                 "osm_key":"amenity","osm_value":"university","type":"house"}},
              {"geometry":{"coordinates":[-56.16,-34.90]},
               "properties":{"name":"La Salle","city":"Montevideo","countrycode":"UY","type":"house","osm_key":"amenity"}},
              {"geometry":{"coordinates":[-51.18,-29.91]},
               "properties":{"name":"Centro","city":"Canoas","state":"Rio Grande do Sul","countrycode":"BR",
                 "osm_key":"place","osm_value":"suburb","type":"district","extent":[-51.19,-29.90,-51.17,-29.93]}}
            ]}""";

    @BeforeEach
    void subir() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/search", ex -> {
            String q = consulta(ex);
            if (q.contains("street=2288 Rua Victor Barreto")) responder(ex, RUA_COM_NUMERO);
            else if (q.contains("street=Rua Victor Barreto")) responder(ex, SO_RUA);
            else responder(ex, "[]");
        });
        servidor.createContext("/reverse", ex -> {
            consulta(ex);
            responder(ex, RUA_COM_NUMERO.substring(1, RUA_COM_NUMERO.length() - 1));
        });
        servidor.createContext("/api/", ex -> {
            consulta(ex);
            responder(ex, PHOTON);
        });
        servidor.createContext("/ws/", ex -> {
            consulta(ex);
            if (ex.getRequestURI().getPath().contains("92010000")) {
                responder(ex, "{\"cep\":\"92010-000\",\"logradouro\":\"Rua Victor Barreto\",\"bairro\":\"Centro\",\"localidade\":\"Canoas\",\"uf\":\"RS\"}");
            } else {
                responder(ex, "{\"erro\":\"true\"}");
            }
        });
        servidor.start();
        String base = "http://127.0.0.1:" + servidor.getAddress().getPort();
        servico = new ServicoEndereco(base, base, base, "http://teste.local", "", 0);
    }

    @AfterEach
    void parar() {
        servidor.stop(0);
    }

    @Test
    void enderecoCompletoUsaBuscaEstruturadaEAchaONumero() {
        List<Lugar> r = servico.buscar("R. Victor Barreto, 2288 - Centro, Canoas - RS", -29.9, -51.2);
        assertThat(r).isNotEmpty();
        Lugar l = r.get(0);
        assertThat(l.titulo()).isEqualTo("Rua Victor Barreto, 2288");
        assertThat(l.detalhe()).isEqualTo("Centro, Canoas - RS");
        assertThat(l.precisao()).isEqualTo("numero");
        assertThat(l.latitude()).isEqualTo(-29.9177);
        assertThat(pedidos).anyMatch(p -> p.contains("state=Rio Grande do Sul") && p.contains("country=Brasil"));
        assertThat(agentes).allMatch(a -> a.startsWith("PetTrack/"));
        // O lugar do Uruguai foi descartado.
        assertThat(r).noneMatch(x -> x.detalhe().contains("Montevideo"));
    }

    @Test
    void numeroQueNaoExisteCaiParaARua() {
        List<Lugar> r = servico.buscar("Rua Victor Barreto, 9999, Canoas RS", null, null);
        assertThat(r.get(0).titulo()).isEqualTo("Rua Victor Barreto");
        assertThat(r.get(0).precisao()).isEqualTo("rua");
        assertThat(r.get(0).caixa()).containsExactly(-29.93, -51.19, -29.91, -51.17);
    }

    @Test
    void cepViraRuaPeloViaCep() {
        List<Lugar> r = servico.buscar("92010-000", null, null);
        assertThat(pedidos).anyMatch(p -> p.startsWith("/ws/92010000/json/"));
        assertThat(r.get(0).titulo()).isEqualTo("Rua Victor Barreto");
        assertThat(r.get(0).detalhe()).isEqualTo("Centro, Canoas - RS");
    }

    @Test
    void sugestoesVemDoPhotonSemOutrosPaises() {
        List<Lugar> r = servico.sugerir("la salle canoas", -29.9, -51.2);
        assertThat(r).extracting(Lugar::titulo).containsExactly("Universidade La Salle", "Centro");
        assertThat(r.get(0).detalhe()).isEqualTo("Avenida Victor Barreto, 2288, Centro, Canoas - RS");
        assertThat(r.get(1).precisao()).isEqualTo("bairro");
        assertThat(r.get(1).caixa()).containsExactly(-29.93, -51.19, -29.90, -51.17);
        assertThat(pedidos).anyMatch(p -> p.startsWith("/api/") && p.contains("lat=-29.90000"));
        assertThat(pedidos).noneMatch(p -> p.startsWith("/search"));
    }

    @Test
    void textoCurtoNaoConsulta() {
        assertThat(servico.sugerir("ru", null, null)).isEmpty();
        assertThat(pedidos).isEmpty();
    }

    @Test
    void enderecoDeUmPonto() {
        var l = servico.endereco(-29.91771, -51.17942);
        assertThat(l).isPresent();
        assertThat(l.get().titulo()).isEqualTo("Rua Victor Barreto, 2288");
        assertThat(l.get().latitude()).isEqualTo(-29.91771);
        servico.endereco(-29.91772, -51.17941);
        assertThat(pedidos.stream().filter(p -> p.startsWith("/reverse")).count()).as("segunda vez sai do cache").isEqualTo(1);
    }

    @Test
    void servicosForaDoAr() {
        var foraDoAr = new ServicoEndereco("http://127.0.0.1:9", "http://127.0.0.1:9", "http://127.0.0.1:9", "x", "", 0);
        assertThatThrownBy(() -> foraDoAr.buscar("Rua A, 10, Canoas", null, null)).isInstanceOf(GeoIndisponivel.class);
        assertThat(foraDoAr.sugerir("Rua A, Canoas", null, null)).isEmpty();
        assertThat(foraDoAr.endereco(-29.9, -51.2)).isEmpty();
    }

    private String consulta(HttpExchange ex) {
        String bruto = ex.getRequestURI().getRawPath() + "?" + ex.getRequestURI().getRawQuery();
        String q = URLDecoder.decode(bruto, StandardCharsets.UTF_8);
        pedidos.add(q);
        agentes.add(ex.getRequestHeaders().getFirst("User-Agent"));
        return q;
    }

    private static void responder(HttpExchange ex, String corpo) throws IOException {
        byte[] b = corpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }
}
