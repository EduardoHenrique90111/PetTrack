package br.com.faro.web;

import br.com.faro.Login;
import br.com.faro.servico.EnvioEmail;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import static br.com.faro.FotosSinteticas.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:faro-contas;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "faro.fotos.pasta=target/fotos-teste-contas",
        "pettrack.seguranca.chave=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=",
        "pettrack.moderadores=moderador@exemplo.com",
        "pettrack.url-publica=http://pettrack.teste"
})
@AutoConfigureMockMvc
@DirtiesContext
class ContaEPermissoesTest {
    private static final String AUTH = "Authorization";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EnvioEmail envio;
    @Autowired JdbcTemplate jdbc;

    private String auth(String email) throws Exception {
        return Login.bearer(Login.token(mvc, envio, email));
    }

    private String auth(String email, String bairro) throws Exception {
        return Login.bearer(Login.token(mvc, envio, email, bairro));
    }

    private JsonNode relato(String email, String tipo, byte[] foto, double lat, double lon, String situacao) throws Exception {
        MockMultipartHttpServletRequestBuilder req = multipart("/api/relatos");
        req.file(new MockMultipartFile("foto", "foto.png", "image/png", foto))
                .header(AUTH, auth(email))
                .param("tipo", tipo).param("latitude", "" + lat).param("longitude", "" + lon)
                .param("especie", "CACHORRO").param("porte", "MEDIO").param("nomePet", "Mel");
        if (situacao != null) req.param("situacao", situacao);
        String body = mvc.perform(req).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    @Test
    void cadastroComSenhaDepoisEntraSoComEmailESenha() throws Exception {
        String email = "senha.teste@exemplo.com";
        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"nome\":\"Sara Senha\",\"proposito\":\"cadastro\"}"))
                .andExpect(status().isOk());
        String codigo = Login.codigoEnviado(envio, email);
        mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"codigo\":\"" + codigo + "\",\"senha\":\"curta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("8 caracteres")));
        mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"codigo\":\"" + codigo + "\",\"senha\":\"gatos2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.temSenha").value(true));

        // Cadastrar de novo o mesmo e-mail não é permitido.
        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"nome\":\"Outra\",\"proposito\":\"cadastro\"}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/entrar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"SENHA.Teste@exemplo.com \",\"senha\":\"gatos2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")));
        mvc.perform(post("/api/auth/entrar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ninguem@exemplo.com\",\"senha\":\"gatos2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("E-mail ou senha incorretos")));

        // 5 senhas erradas seguidas bloqueiam a conta por 15 minutos, mesmo com a senha certa.
        for (int i = 0; i < 4; i++) {
            mvc.perform(post("/api/auth/entrar").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + email + "\",\"senha\":\"errada123\"}")).andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/auth/entrar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"errada123\"}")).andExpect(status().isTooManyRequests());
        mvc.perform(post("/api/auth/entrar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"gatos2026\"}")).andExpect(status().isTooManyRequests());

        // "Esqueci minha senha": código no e-mail + senha nova libera a conta.
        jdbc.update("UPDATE codigo_acesso SET criado_em = criado_em - INTERVAL '2' MINUTE");
        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"proposito\":\"senha\"}"))
                .andExpect(status().isOk());
        String codigo2 = Login.codigoEnviado(envio, email);
        mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"codigo\":\"" + codigo2 + "\",\"senha\":\"cachorros77\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/entrar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"gatos2026\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/entrar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"cachorros77\"}")).andExpect(status().isOk());

        // Pedir "esqueci minha senha" para um e-mail sem conta responde igual e não cria conta.
        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sem.conta@exemplo.com\",\"proposito\":\"senha\"}"))
                .andExpect(status().isOk());
        assertThat(envio.caixaDeTeste()).noneMatch(m -> m.para().equals("sem.conta@exemplo.com"));
    }

    @Test
    void fotoDePerfilQuadradaSoParaQuemEstaLogado() throws Exception {
        String quem = auth("avatar@exemplo.com");
        String corpo = mvc.perform(multipart("/api/usuarios/eu/foto")
                        .file(new MockMultipartFile("foto", "eu.png", "image/png", png(animal(GRAMA, PRETO, BRANCO, 640, 480))))
                        .header(AUTH, quem))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl").value(startsWith("/api/usuarios/")))
                .andReturn().getResponse().getContentAsString();
        String url = json.readTree(corpo).get("fotoUrl").asText();

        byte[] foto = mvc.perform(get(url).header(AUTH, quem)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        var img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(foto));
        assertThat(img.getWidth()).isEqualTo(320);
        assertThat(img.getHeight()).isEqualTo(320);

        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/usuarios/eu/foto")
                        .file(new MockMultipartFile("foto", "x.txt", "text/plain", "não é foto".getBytes()))
                        .header(AUTH, quem))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/usuarios/eu/foto").header(AUTH, quem))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl").doesNotExist());
        mvc.perform(get(url).header(AUTH, quem)).andExpect(status().isNotFound());
    }

    @Test
    void emailsFicamCifradosNoBanco() throws Exception {
        String email = "cifra.teste@exemplo.com";
        relato(email, "PERDIDO", png(animal(GRAMA, PRETO, BRANCO, 320, 240)), -23.55, -46.63, null);
        mvc.perform(get("/api/auth/eu").header(AUTH, auth(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        for (String valor : jdbc.queryForList("SELECT email FROM usuario", String.class)) {
            assertThat(valor).startsWith("v1:").doesNotContain("@");
        }
        for (String valor : jdbc.queryForList("SELECT contato FROM relato", String.class)) {
            assertThat(valor).startsWith("v1:").doesNotContain("@");
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE email_hash IS NULL OR LENGTH(email_hash) <> 64",
                Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE LOWER(email) LIKE '%cifra.teste%'",
                Integer.class)).isZero();
    }

    @Test
    void loginPorCodigoEnviadoAoEmail() throws Exception {
        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"  Ana.Souza@Exemplo.com \",\"nome\":\"Ana Souza\",\"bairro\":\"Vila Mariana\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana.souza@exemplo.com"))
                .andExpect(jsonPath("$.modoTeste").value(true))
                .andExpect(jsonPath("$.minutos").value(10));

        EnvioEmail.Mensagem email = envio.caixaDeTeste().stream()
                .filter(m -> m.para().equals("ana.souza@exemplo.com")).findFirst().orElseThrow();
        String codigo = Login.codigoEnviado(envio, "ana.souza@exemplo.com");
        assertThat(email.texto()).contains("Olá, Ana Souza!").contains(codigo)
                .contains("http://pettrack.teste/#/confirmar?email=ana.souza%40exemplo.com&codigo=" + codigo);

        mvc.perform(get("/api/auth/eu")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/sessao")).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value(nullValue()))
                .andExpect(jsonPath("$.emailConfigurado").value(false));

        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.souza@exemplo.com\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value(containsString("Espere")));

        String errado = codigo.equals("000000") ? "111111" : "000000";
        mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.souza@exemplo.com\",\"codigo\":\"" + errado + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("Restam 4")));

        var resposta = mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.souza@exemplo.com\",\"codigo\":\"" + codigo + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.novo").value(true))
                .andExpect(jsonPath("$.usuario.nome").value("Ana Souza"))
                .andExpect(jsonPath("$.usuario.nomePublico").value("Ana S."))
                .andExpect(jsonPath("$.usuario.bairro").value("Vila Mariana"))
                .andExpect(jsonPath("$.usuario.moderador").value(false))
                .andReturn().getResponse();
        assertThat(resposta.getHeader("Set-Cookie")).contains("pt_sessao=").contains("HttpOnly").contains("SameSite=Lax");
        String token = json.readTree(resposta.getContentAsString()).get("token").asText();

        mvc.perform(get("/api/auth/eu").header(AUTH, Login.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana.souza@exemplo.com"));
        mvc.perform(get("/api/auth/sessao").header(AUTH, Login.bearer(token)))
                .andExpect(jsonPath("$.usuario.email").value("ana.souza@exemplo.com"));

        mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.souza@exemplo.com\",\"codigo\":\"" + codigo + "\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/sair").header(AUTH, Login.bearer(token))).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/eu").header(AUTH, Login.bearer(token))).andExpect(status().isUnauthorized());
    }

    @Test
    void codigoTravaDepoisDeCincoErrosEEmailInvalidoERecusado() throws Exception {
        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"nao-e-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("e-mail válido")));

        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"erra@exemplo.com\"}"))
                .andExpect(status().isOk());
        String codigo = Login.codigoEnviado(envio, "erra@exemplo.com");
        String errado = codigo.equals("123456") ? "654321" : "123456";
        for (int i = 0; i < 4; i++) {
            mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"erra@exemplo.com\",\"codigo\":\"" + errado + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"erra@exemplo.com\",\"codigo\":\"" + errado + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("muitas vezes")));
        mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"erra@exemplo.com\",\"codigo\":\"" + codigo + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soODonoEncerraEModeracaoRemoveDenunciado() throws Exception {
        mvc.perform(multipart("/api/relatos")
                        .file(new MockMultipartFile("foto", "f.png", "image/png", png(animal(GRAMA, CARAMELO, null, 64, 64))))
                        .param("tipo", "PERDIDO").param("latitude", "-23.5").param("longitude", "-46.6"))
                .andExpect(status().isUnauthorized());

        long id = relato("dono@exemplo.com", "PERDIDO", png(animal(GRAMA, PRETO, BRANCO, 320, 240)), -23.58, -46.64, null)
                .at("/relato/id").asLong();
        mvc.perform(get("/api/relatos/" + id).header(AUTH, auth("dono@exemplo.com"))).andExpect(jsonPath("$.meu").value(true));
        mvc.perform(get("/api/relatos/" + id).header(AUTH, auth("vizinho@exemplo.com"))).andExpect(jsonPath("$.meu").value(false));
        mvc.perform(get("/api/relatos/meus").header(AUTH, auth("dono@exemplo.com"))).andExpect(jsonPath("$[0].id").value(id));

        mvc.perform(post("/api/relatos/" + id + "/encerrar").header(AUTH, auth("vizinho@exemplo.com"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reencontrado\":false}"))
                .andExpect(status().isForbidden());

        String denuncia = "{\"motivo\":\"VENDA\",\"detalhe\":\"Anúncio com preço\"}";
        mvc.perform(post("/api/relatos/" + id + "/denunciar").header(AUTH, auth("dono@exemplo.com"))
                        .contentType(MediaType.APPLICATION_JSON).content(denuncia))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/relatos/" + id + "/denunciar").header(AUTH, auth("vizinho@exemplo.com"))
                        .contentType(MediaType.APPLICATION_JSON).content(denuncia))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/relatos/" + id + "/denunciar").header(AUTH, auth("vizinho@exemplo.com"))
                        .contentType(MediaType.APPLICATION_JSON).content(denuncia))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/moderacao/denuncias").header(AUTH, auth("vizinho@exemplo.com"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/moderacao/denuncias").header(AUTH, auth("moderador@exemplo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].relato.id").value(id))
                .andExpect(jsonPath("$[0].total").value(1))
                .andExpect(jsonPath("$[0].motivos['Suspeita de venda de animal']").value(1));
        mvc.perform(get("/api/moderacao/resumo").header(AUTH, auth("moderador@exemplo.com")))
                .andExpect(jsonPath("$.denunciasPendentes").value(1));

        mvc.perform(post("/api/moderacao/relatos/" + id + "/remover").header(AUTH, auth("moderador@exemplo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REMOVIDO"));
        mvc.perform(get("/api/relatos/" + id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/relatos/" + id + "/foto")).andExpect(status().isNotFound());
        mvc.perform(get("/api/notificacoes").header(AUTH, auth("dono@exemplo.com")))
                .andExpect(jsonPath("$[0].mensagem").value(containsString("removido pela moderação")));
        mvc.perform(get("/api/conquistas/eu").header(AUTH, auth("vizinho@exemplo.com")))
                .andExpect(jsonPath("$.contagens.denunciasAceitas").value(1));
    }

    @Test
    void petCadastradoNoServidorViraAlertaComAFotoDele() throws Exception {
        String body = mvc.perform(multipart("/api/animais")
                        .file(new MockMultipartFile("foto", "thor.png", "image/png", png(animal(GRAMA, CARAMELO, null, 400, 300))))
                        .header(AUTH, auth("tutor.pet@exemplo.com"))
                        .param("nome", "Thor").param("especie", "CACHORRO").param("porte", "GRANDE")
                        .param("raca", "Golden Retriever").param("sinais", "Mancha clara no focinho"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fotoUrl").value(startsWith("/api/animais/")))
                .andExpect(jsonPath("$.perdido").value(false))
                .andReturn().getResponse().getContentAsString();
        long animalId = json.readTree(body).get("id").asLong();

        mvc.perform(get("/api/animais")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/animais").header(AUTH, auth("tutor.pet@exemplo.com"))).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/animais/" + animalId).header(AUTH, auth("curioso@exemplo.com"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/animais/" + animalId + "/foto").header(AUTH, auth("curioso@exemplo.com"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/animais/" + animalId + "/foto").header(AUTH, auth("tutor.pet@exemplo.com")))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_JPEG));

        mvc.perform(multipart("/api/relatos").header(AUTH, auth("curioso@exemplo.com"))
                        .param("tipo", "PERDIDO").param("animalId", "" + animalId)
                        .param("latitude", "-23.59").param("longitude", "-46.63"))
                .andExpect(status().isNotFound());

        String alerta = mvc.perform(multipart("/api/relatos").header(AUTH, auth("tutor.pet@exemplo.com"))
                        .param("tipo", "PERDIDO").param("animalId", "" + animalId)
                        .param("latitude", "-23.59").param("longitude", "-46.63"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.relato.nomePet").value("Thor"))
                .andExpect(jsonPath("$.relato.porte").value("GRANDE"))
                .andReturn().getResponse().getContentAsString();
        long alertaId = json.readTree(alerta).at("/relato/id").asLong();

        // O mesmo pet não ganha um segundo alerta aberto.
        mvc.perform(multipart("/api/relatos").header(AUTH, auth("tutor.pet@exemplo.com"))
                        .param("tipo", "PERDIDO").param("animalId", "" + animalId)
                        .param("latitude", "-23.59").param("longitude", "-46.63"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("já tem um alerta aberto")));

        mvc.perform(get("/api/animais/" + animalId).header(AUTH, auth("tutor.pet@exemplo.com")))
                .andExpect(jsonPath("$.perdido").value(true))
                .andExpect(jsonPath("$.alertaId").value(alertaId));

        mvc.perform(multipart("/api/animais/" + animalId).with(r -> { r.setMethod("PUT"); return r; })
                        .header(AUTH, auth("tutor.pet@exemplo.com")).param("nome", "Thor Jr").param("especie", "CACHORRO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Thor Jr"))
                .andExpect(jsonPath("$.fotoUrl").isString());

        mvc.perform(delete("/api/animais/" + animalId).header(AUTH, auth("curioso@exemplo.com"))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/animais/" + animalId).header(AUTH, auth("tutor.pet@exemplo.com"))).andExpect(status().isNoContent());
        mvc.perform(get("/api/relatos/" + alertaId)).andExpect(status().isOk());
        mvc.perform(get("/api/conquistas/eu").header(AUTH, auth("tutor.pet@exemplo.com")))
                .andExpect(jsonPath("$.contagens.pets").value(1))
                .andExpect(jsonPath("$.contagens.relatos").value(1))
                .andExpect(jsonPath("$.nivel.xp").value(140));
    }

    @Test
    void conversaPontosERankingDoBairro() throws Exception {
        String tutor = auth("tutor.chat@exemplo.com", "Bairro Teste");
        String localizador = auth("achou@exemplo.com", "Bairro Teste");
        JsonNode perdido = relato("tutor.chat@exemplo.com", "PERDIDO", png(animal(GRAMA, CARAMELO, null, 640, 480)), -22.9003, -43.1739, null);
        JsonNode achado = relato("achou@exemplo.com", "ENCONTRADO", png(animal(CALCADA, CARAMELO, null, 480, 640)), -22.9120, -43.1800, "ESTOU_COM_ELE");
        assertThat(achado.get("matches")).hasSize(1);
        long matchId = achado.get("matches").get(0).get("id").asLong();

        mvc.perform(get("/api/conversas").header(AUTH, localizador)).andExpect(jsonPath("$", hasSize(0)));
        String r = mvc.perform(post("/api/matches/" + matchId + "/resposta").header(AUTH, tutor)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resposta\":\"TALVEZ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.souTutor").value(true))
                .andReturn().getResponse().getContentAsString();
        long conversaId = json.readTree(r).get("conversaId").asLong();

        mvc.perform(get("/api/conversas").header(AUTH, localizador))
                .andExpect(jsonPath("$[0].id").value(conversaId))
                .andExpect(jsonPath("$[0].souTutor").value(false))
                .andExpect(jsonPath("$[0].outroNome").value("Tutor.chat T."));
        mvc.perform(post("/api/conversas/" + conversaId + "/mensagens").header(AUTH, localizador)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Oi! Ele está aqui em casa, bem alimentado.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.minha").value(true));
        mvc.perform(post("/api/conversas/" + conversaId + "/mensagens").header(AUTH, localizador)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/conversas").header(AUTH, tutor)).andExpect(jsonPath("$[0].naoLidas").value(1));
        mvc.perform(get("/api/conversas/" + conversaId).header(AUTH, tutor))
                .andExpect(jsonPath("$.mensagens", hasSize(1)))
                .andExpect(jsonPath("$.mensagens[0].minha").value(false));
        mvc.perform(get("/api/conversas").header(AUTH, tutor)).andExpect(jsonPath("$[0].naoLidas").value(0));
        mvc.perform(get("/api/conversas/" + conversaId).header(AUTH, auth("intruso@exemplo.com"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/notificacoes/nao-lidas").header(AUTH, tutor)).andExpect(jsonPath("$.naoLidas").value(greaterThanOrEqualTo(2)));
        mvc.perform(post("/api/notificacoes/lidas").header(AUTH, tutor)).andExpect(status().isNoContent());
        mvc.perform(get("/api/notificacoes/nao-lidas").header(AUTH, tutor)).andExpect(jsonPath("$.naoLidas").value(0));

        long perdidoId = perdido.at("/relato/id").asLong();
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/conquistas/comparacao").header(AUTH, localizador)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"relatoId\":" + perdidoId + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.contagens.comparacoes").value(1));
        }
        mvc.perform(get("/api/conquistas/eu").header(AUTH, localizador))
                .andExpect(jsonPath("$.nivel.xp").value(120))
                .andExpect(jsonPath("$.sequencia").value(1))
                .andExpect(jsonPath("$.medalhas", hasSize(8)));
        mvc.perform(get("/api/conquistas/ranking").header(AUTH, tutor))
                .andExpect(jsonPath("$.escopo").value("Bairro Teste"))
                .andExpect(jsonPath("$.itens", hasSize(2)))
                .andExpect(jsonPath("$.itens[0].nome").value("Achou T."))
                .andExpect(jsonPath("$.itens[0].xp").value(120))
                .andExpect(jsonPath("$.itens[1].eu").value(true));
    }

    @Test
    void perfilETemaFicamSalvos() throws Exception {
        String quem = auth("tema@exemplo.com");
        mvc.perform(put("/api/usuarios/eu").header(AUTH, quem).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tema\":\"noite\",\"bairro\":\"Moema\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tema").value("noite"))
                .andExpect(jsonPath("$.bairro").value("Moema"));
        mvc.perform(get("/api/auth/eu").header(AUTH, quem)).andExpect(jsonPath("$.tema").value("noite"));
        mvc.perform(put("/api/usuarios/eu").header(AUTH, quem).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tema\":\"<script>\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/usuarios/eu").contentType(MediaType.APPLICATION_JSON).content("{\"tema\":\"noite\"}"))
                .andExpect(status().isUnauthorized());
    }
}
