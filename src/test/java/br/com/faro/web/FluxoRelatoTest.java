package br.com.faro.web;

import br.com.faro.FotosSinteticas;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static br.com.faro.FotosSinteticas.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:faro-teste;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "faro.fotos.pasta=target/fotos-teste"
})
@AutoConfigureMockMvc
@DirtiesContext
class FluxoRelatoTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private JsonNode cadastrar(String tipo, byte[] foto, double lat, double lon, String contato, String extra) throws Exception {
        var req = multipart("/api/relatos")
                .file(new MockMultipartFile("foto", "foto.png", "image/png", foto))
                .param("tipo", tipo).param("latitude", "" + lat).param("longitude", "" + lon)
                .param("contato", contato).param("especie", "CACHORRO").param("porte", "MEDIO");
        if (extra != null) req.param("situacao", extra);
        req.param("nomePet", "Mel");   // o formulário pode mandar o nome mesmo para encontrado
        String body = mvc.perform(req).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    @Test
    void perdidoEEncontradoParecidoGeramMatchAvisoEResposta() throws Exception {
        byte[] mel = png(animal(GRAMA, CARAMELO, null, 640, 480));
        JsonNode perdido = cadastrar("PERDIDO", mel, -23.5503, -46.6339, "tutora@exemplo.com", null);
        long idPerdido = perdido.at("/relato/id").asLong();
        assertThat(perdido.at("/relato/cores").toString()).contains("caramelo");
        assertThat(perdido.at("/relato/localAproximado").asBoolean()).isTrue();
        assertThat(perdido.toString()).doesNotContain("tutora@exemplo.com");

        // Outro cachorro, preto e branco, no mesmo bairro: não deve virar match forte
        cadastrar("ENCONTRADO", png(animal(GRAMA, PRETO, BRANCO, 640, 480)), -23.552, -46.635, "a@exemplo.com", "VI_PASSANDO");

        // O mesmo cachorro caramelo, outra foto, a ~1,5 km
        byte[] vista = png(animal(CALCADA, CARAMELO, null, 480, 640));
        JsonNode achado = cadastrar("ENCONTRADO", vista, -23.5620, -46.6400, "localizador@exemplo.com", "ESTOU_COM_ELE");
        assertThat(achado.at("/relato/nomePet").isNull()).isTrue();
        JsonNode matches = achado.get("matches");
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).at("/perdido/id").asLong()).isEqualTo(idPerdido);
        assertThat(matches.get(0).get("status").asText()).isEqualTo("NOTIFICADO");
        assertThat(matches.get(0).get("nivel").asText()).isIn("MUITO_PARECIDO", "PARECIDO");
        // Quem está com o animal também tem o local publicado só na célula de 500 m
        assertThat(achado.at("/relato/localAproximado").asBoolean()).isTrue();
        long idMatch = matches.get(0).get("id").asLong();

        mvc.perform(get("/api/notificacoes").param("contato", "tutora@exemplo.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchId").value(idMatch))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.containsString("Alguém está com um animal")))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.containsString("Só você pode confirmar")))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("%"))));

        mvc.perform(get("/api/relatos/" + idPerdido + "/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(idMatch));

        mvc.perform(post("/api/matches/" + idMatch + "/resposta").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resposta\":\"E_MEU\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));

        mvc.perform(get("/api/notificacoes").param("contato", "localizador@exemplo.com"))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.containsString("é o pet dele")));

        // "É o meu" encerra os dois casos: saem do mapa e não geram novos matches
        mvc.perform(get("/api/relatos/" + idPerdido)).andExpect(jsonPath("$.status").value("REENCONTRADO"));
        mvc.perform(get("/api/relatos/" + achado.at("/relato/id").asLong())).andExpect(jsonPath("$.status").value("REENCONTRADO"));

        mvc.perform(post("/api/relatos/" + idPerdido + "/encerrar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reencontrado\":true}"))
                .andExpect(jsonPath("$.status").value("REENCONTRADO"));

        mvc.perform(get("/api/relatos/" + idPerdido + "/foto"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
    }

    @Test
    void semCoordenadasUsaOGpsDaFoto() throws Exception {
        byte[] foto = getClass().getResourceAsStream("/foto-com-gps.jpg").readAllBytes();
        String body = mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "foto.jpg", "image/jpeg", foto))
                        .param("tipo", "ENCONTRADO").param("contato", "gps@exemplo.com").param("situacao", "VI_PASSANDO"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode r = json.readTree(body).get("relato");
        assertThat(r.get("latitude").asDouble()).isBetween(-23.551, -23.550);
        assertThat(r.get("longitude").asDouble()).isBetween(-46.635, -46.633);

        mvc.perform(multipart("/api/relatos/metadados-foto").file(new MockMultipartFile("foto", "foto.jpg", "image/jpeg", foto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitude").isNumber());

        // Foto sem GPS e sem coordenadas: pede a localização
        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "f.png", "image/png", png(animal(GRAMA, CARAMELO, null, 64, 64))))
                        .param("tipo", "ENCONTRADO").param("contato", "x@y.com"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("localização")));
    }

    @Test
    void fotoPublicadaNaoTemGpsELocalDoTutorFicaNaCelula() throws Exception {
        byte[] foto = getClass().getResourceAsStream("/foto-com-gps.jpg").readAllBytes();   // GPS -23.5503, -46.6339
        String body = mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "foto.jpg", "image/jpeg", foto))
                        .param("tipo", "PERDIDO").param("contato", "casa@exemplo.com").param("nomePet", "Rex"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode r = json.readTree(body).get("relato");

        // O ponto público é o centro da célula, não o ponto da foto
        double[] centro = br.com.faro.match.Geo.centroDaCelula(-23.5503, -46.6339, 500);
        assertThat(r.get("latitude").asDouble()).isCloseTo(centro[0], org.assertj.core.data.Offset.offset(1e-5));
        assertThat(r.get("longitude").asDouble()).isCloseTo(centro[1], org.assertj.core.data.Offset.offset(1e-5));

        // A foto publicada foi regravada sem metadados: não dá para tirar o GPS dela
        byte[] publicada = mvc.perform(get("/api/relatos/" + r.get("id").asLong() + "/foto"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        mvc.perform(multipart("/api/relatos/metadados-foto").file(new MockMultipartFile("foto", "p.jpg", "image/jpeg", publicada)))
                .andExpect(jsonPath("$.latitude").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.tiradaEm").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void validaEntrada() throws Exception {
        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "x.txt", "text/plain", "não é imagem".getBytes()))
                        .param("tipo", "PERDIDO").param("latitude", "-23.5").param("longitude", "-46.6")
                        .param("contato", "x@y.com"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "f.png", "image/png", FotosSinteticas.png(animal(GRAMA, CARAMELO, null, 64, 64))))
                        .param("tipo", "PERDIDO").param("latitude", "-23.5").param("longitude", "-46.6")
                        .param("contato", "x@y.com").param("raioKm", "50"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/relatos/99999")).andExpect(status().isNotFound());
    }
}
