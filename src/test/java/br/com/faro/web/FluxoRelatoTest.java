package br.com.faro.web;

import br.com.faro.FotosSinteticas;
import br.com.faro.Login;
import br.com.faro.servico.EnvioEmail;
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
        "faro.fotos.pasta=target/fotos-teste",
        "pettrack.seguranca.chave=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=",
        "pettrack.moderadores=moderacao@exemplo.com"
})
@AutoConfigureMockMvc
@DirtiesContext
class FluxoRelatoTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EnvioEmail envio;

    private String auth(String email) throws Exception {
        return Login.bearer(Login.token(mvc, envio, email));
    }

    private JsonNode cadastrar(String tipo, byte[] foto, double lat, double lon, String contato, String extra) throws Exception {
        var req = multipart("/api/relatos")
                .file(new MockMultipartFile("foto", "foto.png", "image/png", foto))
                .param("tipo", tipo).param("latitude", "" + lat).param("longitude", "" + lon)
                .header("Authorization", auth(contato)).param("especie", "CACHORRO").param("porte", "MEDIO");
        if (extra != null) req.param("situacao", extra);
        req.param("nomePet", "Mel");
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

        cadastrar("ENCONTRADO", png(animal(GRAMA, PRETO, BRANCO, 640, 480)), -23.552, -46.635, "a@exemplo.com", "VI_PASSANDO");

        byte[] vista = png(animal(CALCADA, CARAMELO, null, 480, 640));
        JsonNode achado = cadastrar("ENCONTRADO", vista, -23.5620, -46.6400, "localizador@exemplo.com", "ESTOU_COM_ELE");
        assertThat(achado.at("/relato/nomePet").isNull()).isTrue();
        JsonNode matches = achado.get("matches");
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).at("/perdido/id").asLong()).isEqualTo(idPerdido);
        assertThat(matches.get(0).get("status").asText()).isEqualTo("NOTIFICADO");
        assertThat(matches.get(0).get("nivel").asText()).isIn("MUITO_PARECIDO", "PARECIDO");
        assertThat(achado.at("/relato/localAproximado").asBoolean()).isTrue();
        long idMatch = matches.get(0).get("id").asLong();

        mvc.perform(get("/api/notificacoes").header("Authorization", auth("tutora@exemplo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchId").value(idMatch))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.containsString("Alguém está com um animal")))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.containsString("Só você pode confirmar")))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("%"))));

        mvc.perform(get("/api/relatos/" + idPerdido + "/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(idMatch));

        mvc.perform(post("/api/matches/" + idMatch + "/resposta").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", auth("localizador@exemplo.com"))
                        .content("{\"resposta\":\"E_MEU\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/matches/" + idMatch + "/resposta").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", auth("tutora@exemplo.com"))
                        .content("{\"resposta\":\"E_MEU\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"))
                .andExpect(jsonPath("$.conversaId").isNumber());

        mvc.perform(get("/api/notificacoes").header("Authorization", auth("localizador@exemplo.com")))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.containsString("é o pet dele")));

        mvc.perform(get("/api/conversas").header("Authorization", auth("localizador@exemplo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchId").value(idMatch));

        mvc.perform(get("/api/relatos/" + idPerdido)).andExpect(jsonPath("$.status").value("REENCONTRADO"));
        mvc.perform(get("/api/relatos/" + achado.at("/relato/id").asLong())).andExpect(jsonPath("$.status").value("REENCONTRADO"));

        mvc.perform(get("/api/estatisticas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reencontros").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.alertasUltimas24h").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));

        mvc.perform(post("/api/relatos/" + idPerdido + "/encerrar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reencontrado\":true}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/relatos/" + idPerdido + "/encerrar").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", auth("tutora@exemplo.com"))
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
                        .header("Authorization", auth("gps@exemplo.com"))
                        .param("tipo", "ENCONTRADO").param("situacao", "VI_PASSANDO"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode r = json.readTree(body).get("relato");
        assertThat(r.get("latitude").asDouble()).isBetween(-23.551, -23.550);
        assertThat(r.get("longitude").asDouble()).isBetween(-46.635, -46.633);

        mvc.perform(multipart("/api/relatos/metadados-foto").file(new MockMultipartFile("foto", "foto.jpg", "image/jpeg", foto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitude").isNumber());

        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "f.png", "image/png", png(animal(GRAMA, CARAMELO, null, 64, 64))))
                        .header("Authorization", auth("xis@exemplo.com"))
                        .param("tipo", "ENCONTRADO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("localização")));
    }

    @Test
    void fotoPublicadaNaoTemGpsELocalDoTutorFicaNaCelula() throws Exception {
        byte[] foto = getClass().getResourceAsStream("/foto-com-gps.jpg").readAllBytes();
        String body = mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "foto.jpg", "image/jpeg", foto))
                        .header("Authorization", auth("casa@exemplo.com"))
                        .param("tipo", "PERDIDO").param("nomePet", "Rex"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode r = json.readTree(body).get("relato");

        double[] centro = br.com.faro.match.Geo.centroDaCelula(-23.5503, -46.6339, 500);
        assertThat(r.get("latitude").asDouble()).isCloseTo(centro[0], org.assertj.core.data.Offset.offset(1e-5));
        assertThat(r.get("longitude").asDouble()).isCloseTo(centro[1], org.assertj.core.data.Offset.offset(1e-5));

        byte[] publicada = mvc.perform(get("/api/relatos/" + r.get("id").asLong() + "/foto"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        mvc.perform(multipart("/api/relatos/metadados-foto").file(new MockMultipartFile("foto", "p.jpg", "image/jpeg", publicada)))
                .andExpect(jsonPath("$.latitude").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.tiradaEm").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void buscaPorAreaNaoRevelaOPontoExatoDeQuemPublicou() throws Exception {
        double lat = -23.6101, lon = -46.7012;
        JsonNode r = cadastrar("PERDIDO", png(animal(GRAMA, CARAMELO, null, 64, 64)), lat, lon, "privado@exemplo.com", null).get("relato");
        long id = r.get("id").asLong();
        double[] centro = br.com.faro.match.Geo.centroDaCelula(lat, lon, 500);
        double d = 0.00005;
        assertThat(Math.abs(centro[0] - lat) > d || Math.abs(centro[1] - lon) > d).as("o centro da célula fica longe do ponto").isTrue();

        String pertoDoPontoReal = mvc.perform(get("/api/relatos").param("latMin", "" + (lat - d)).param("latMax", "" + (lat + d))
                        .param("lonMin", "" + (lon - d)).param("lonMax", "" + (lon + d)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(pertoDoPontoReal).findValuesAsText("id")).doesNotContain("" + id);

        String pertoDoCentro = mvc.perform(get("/api/relatos").param("latMin", "" + (centro[0] - d)).param("latMax", "" + (centro[0] + d))
                        .param("lonMin", "" + (centro[1] - d)).param("lonMax", "" + (centro[1] + d)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(pertoDoCentro).findValuesAsText("id")).contains("" + id);

        // Encontrado sem dizer a situação também fica com o local aproximado.
        String semSituacao = mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "f.png", "image/png", png(animal(GRAMA, PRETO, null, 64, 64))))
                        .header("Authorization", auth("privado@exemplo.com"))
                        .param("tipo", "ENCONTRADO").param("latitude", "" + lat).param("longitude", "" + lon))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(semSituacao).at("/relato/localAproximado").asBoolean()).isTrue();
    }

    @Test
    void validaEntrada() throws Exception {
        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "x.txt", "text/plain", "não é imagem".getBytes()))
                        .header("Authorization", auth("xis@exemplo.com"))
                        .param("tipo", "PERDIDO").param("latitude", "-23.5").param("longitude", "-46.6"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "f.png", "image/png", FotosSinteticas.png(animal(GRAMA, CARAMELO, null, 64, 64))))
                        .header("Authorization", auth("xis@exemplo.com"))
                        .param("tipo", "PERDIDO").param("latitude", "-23.5").param("longitude", "-46.6")
                        .param("raioKm", "50"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "f.png", "image/png", FotosSinteticas.png(animal(GRAMA, CARAMELO, null, 64, 64))))
                        .param("tipo", "PERDIDO").param("latitude", "-23.5").param("longitude", "-46.6"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/relatos/99999")).andExpect(status().isNotFound());
    }
}
