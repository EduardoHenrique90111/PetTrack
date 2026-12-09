package br.com.faro;

import br.com.faro.servico.EnvioEmail;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public final class Login {
    private static final Map<String, String> TOKENS = new ConcurrentHashMap<>();
    private static final Pattern CODIGO = Pattern.compile("(\\d{6})");
    private static final ObjectMapper JSON = new ObjectMapper();

    private Login() {}

    public static String token(MockMvc mvc, EnvioEmail envio, String email) throws Exception {
        return token(mvc, envio, email, null);
    }

    public static String token(MockMvc mvc, EnvioEmail envio, String email, String bairro) throws Exception {
        String chave = System.identityHashCode(envio) + ":" + email;
        String salvo = TOKENS.get(chave);
        if (salvo != null) return salvo;
        String nome = Character.toUpperCase(email.charAt(0)) + email.substring(1, email.indexOf('@')) + " Teste";
        String pedido = JSON.writeValueAsString(bairro == null
                ? Map.of("email", email, "nome", nome)
                : Map.of("email", email, "nome", nome, "bairro", bairro));
        mvc.perform(post("/api/auth/codigo").contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isOk());
        String corpo = mvc.perform(post("/api/auth/verificar").contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(Map.of("email", email, "codigo", codigoEnviado(envio, email)))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = JSON.readTree(corpo).get("token").asText();
        TOKENS.put(chave, token);
        return token;
    }

    public static String codigoEnviado(EnvioEmail envio, String email) {
        return envio.caixaDeTeste().stream()
                .filter(m -> m.para().equals(email) && m.assunto().startsWith("Seu código"))
                .findFirst()
                .map(m -> {
                    Matcher x = CODIGO.matcher(m.assunto());
                    if (!x.find()) throw new AssertionError("Sem código no e-mail: " + m.assunto());
                    return x.group(1);
                })
                .orElseThrow(() -> new AssertionError("Nenhum código enviado para " + email));
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }
}
