package br.com.faro.servico;

import br.com.faro.seguranca.CifraEmail;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class EnvioEmail {
    private static final Logger log = LoggerFactory.getLogger(EnvioEmail.class);
    private static final int MAX_GUARDADAS = 100;

    public record Mensagem(String para, String assunto, String texto) {}

    private final JavaMailSender remetenteSmtp;
    private final boolean temSenha;
    private final String usuario;
    private final String remetente;
    private final String nomeRemetente;
    private final Deque<Mensagem> caixaDeTeste = new ConcurrentLinkedDeque<>();
    /** Endereço do script do Google (Apps Script) que envia pelo Gmail via HTTPS; vazio = usa SMTP. */
    private final String scriptUrl;
    private final String scriptSegredo;
    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final ObjectMapper JSON = new ObjectMapper();

    public EnvioEmail(ObjectProvider<JavaMailSender> smtp,
                      @Value("${spring.mail.username:}") String usuario,
                      @Value("${pettrack.email.remetente:}") String remetente,
                      @Value("${pettrack.email.nome:PetTrack}") String nomeRemetente,
                      @Value("${pettrack.email.script-url:}") String scriptUrl,
                      @Value("${pettrack.email.script-segredo:}") String scriptSegredo) {
        this.scriptUrl = scriptUrl == null ? "" : scriptUrl.strip();
        this.scriptSegredo = scriptSegredo == null ? "" : scriptSegredo.strip();
        this.remetenteSmtp = smtp.getIfAvailable();
        if (remetenteSmtp instanceof JavaMailSenderImpl impl && impl.getPassword() != null) {
            impl.setPassword(impl.getPassword().replace(" ", ""));
        }
        String senha = remetenteSmtp instanceof JavaMailSenderImpl impl ? impl.getPassword() : null;
        // Sem senha, ou ainda com o texto de exemplo do README, o envio falharia e ninguém entraria.
        this.temSenha = !(remetenteSmtp instanceof JavaMailSenderImpl)
                || (senha != null && !senha.isBlank() && !senha.toUpperCase().contains("COLE_AQUI"));
        this.usuario = usuario == null ? "" : usuario.trim();
        this.remetente = remetente == null || remetente.isBlank() ? this.usuario : remetente.trim();
        this.nomeRemetente = nomeRemetente;
        if (porScript()) {
            log.info("E-mail ligado: as mensagens saem pelo script do Google (Gmail via HTTPS)");
        } else if (configurado()) {
            log.info("E-mail ligado: as mensagens saem de {}", this.remetente);
        } else if (!this.usuario.isBlank() && !temSenha) {
            log.warn("E-mail em MODO DE TESTE: falta a senha de app do Gmail em config/application.properties "
                    + "(spring.mail.password). Os códigos de acesso aparecem aqui no console.");
        } else {
            log.warn("E-mail em MODO DE TESTE: nenhuma conta configurada (spring.mail.username). "
                    + "Os códigos de acesso aparecem aqui no console. Veja o README para ligar o Gmail.");
        }
    }

    public boolean configurado() {
        return porScript() || (remetenteSmtp != null && !usuario.isBlank() && temSenha);
    }

    private boolean porScript() {
        return scriptUrl.startsWith("https://") || scriptUrl.startsWith("http://localhost:")
                || scriptUrl.startsWith("http://127.0.0.1:");
    }

    public void enviar(String para, String assunto, String texto, String html) {
        if (!configurado()) {
            guardarTeste(new Mensagem(para, assunto, texto));
            log.warn("""

                    ===== E-MAIL (modo de teste) =====
                    Para: {}
                    Assunto: {}
                    {}
                    ==================================""", CifraEmail.mascarar(para), assunto, texto);
            return;
        }
        if (porScript()) {
            enviarPorScript(para, assunto, texto, html);
            return;
        }
        try {
            MimeMessage msg = remetenteSmtp.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(msg, true, "UTF-8");
            h.setFrom(new InternetAddress(remetente, nomeRemetente, "UTF-8"));
            h.setTo(para);
            h.setSubject(assunto);
            h.setText(texto, html);
            remetenteSmtp.send(msg);
            log.info("E-mail \"{}\" enviado para {}", assunto, CifraEmail.mascarar(para));
        } catch (Exception e) {
            log.error("Falha ao enviar e-mail para {}: {}", CifraEmail.mascarar(para), e.getMessage());
            throw new EnvioIndisponivel("Não conseguimos enviar o e-mail agora. Tente de novo em instantes.");
        }
    }

    @Async
    public void enviarEmSegundoPlano(String para, String assunto, String texto, String html) {
        try {
            enviar(para, assunto, texto, html);
        } catch (Exception e) {
            log.warn("Aviso por e-mail não enviado para {}: {}", CifraEmail.mascarar(para), e.getMessage());
        }
    }

    private void enviarPorScript(String para, String assunto, String texto, String html) {
        try {
            Map<String, String> corpo = new LinkedHashMap<>();
            corpo.put("segredo", scriptSegredo);
            corpo.put("para", para);
            corpo.put("assunto", assunto);
            corpo.put("texto", texto);
            corpo.put("html", html);
            corpo.put("nome", nomeRemetente);
            HttpRequest req = HttpRequest.newBuilder(URI.create(scriptUrl))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(corpo), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            JsonNode r = lerResposta(resp.body());
            if (resp.statusCode() != 200 || r == null || !r.path("ok").asBoolean(false)) {
                String motivo = r == null ? "HTTP " + resp.statusCode() : r.path("erro").asText("desconhecido");
                throw new IllegalStateException("script respondeu: " + motivo);
            }
            log.info("E-mail \"{}\" enviado para {} (script do Google)", assunto, CifraEmail.mascarar(para));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EnvioIndisponivel("Não conseguimos enviar o e-mail agora. Tente de novo em instantes.");
        } catch (Exception e) {
            log.error("Falha ao enviar e-mail para {} pelo script: {}", CifraEmail.mascarar(para), e.getMessage());
            throw new EnvioIndisponivel("Não conseguimos enviar o e-mail agora. Tente de novo em instantes.");
        }
    }

    private static JsonNode lerResposta(String corpo) {
        try {
            return corpo == null ? null : JSON.readTree(corpo);
        } catch (Exception e) {
            return null; // página de erro do Google em HTML
        }
    }

    public List<Mensagem> caixaDeTeste() {
        return new ArrayList<>(caixaDeTeste);
    }

    private void guardarTeste(Mensagem m) {
        caixaDeTeste.addFirst(m);
        while (caixaDeTeste.size() > MAX_GUARDADAS) caixaDeTeste.pollLast();
    }
}
