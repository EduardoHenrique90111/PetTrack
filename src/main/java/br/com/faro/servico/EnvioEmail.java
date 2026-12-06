package br.com.faro.servico;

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

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class EnvioEmail {
    private static final Logger log = LoggerFactory.getLogger(EnvioEmail.class);
    private static final int MAX_GUARDADAS = 100;

    public record Mensagem(String para, String assunto, String texto) {}

    private final JavaMailSender remetenteSmtp;
    private final String usuario;
    private final String remetente;
    private final String nomeRemetente;
    private final Deque<Mensagem> caixaDeTeste = new ConcurrentLinkedDeque<>();

    public EnvioEmail(ObjectProvider<JavaMailSender> smtp,
                      @Value("${spring.mail.username:}") String usuario,
                      @Value("${pettrack.email.remetente:}") String remetente,
                      @Value("${pettrack.email.nome:PetTrack}") String nomeRemetente) {
        this.remetenteSmtp = smtp.getIfAvailable();
        if (remetenteSmtp instanceof JavaMailSenderImpl impl && impl.getPassword() != null) {
            impl.setPassword(impl.getPassword().replace(" ", ""));
        }
        this.usuario = usuario == null ? "" : usuario.trim();
        this.remetente = remetente == null || remetente.isBlank() ? this.usuario : remetente.trim();
        this.nomeRemetente = nomeRemetente;
        if (configurado()) {
            log.info("E-mail ligado: as mensagens saem de {}", this.remetente);
        } else {
            log.warn("E-mail em MODO DE TESTE: nenhuma conta configurada (spring.mail.username). "
                    + "Os códigos de acesso aparecem aqui no console. Veja o README para ligar o Gmail.");
        }
    }

    public boolean configurado() {
        return remetenteSmtp != null && !usuario.isBlank();
    }

    public void enviar(String para, String assunto, String texto, String html) {
        if (!configurado()) {
            guardarTeste(new Mensagem(para, assunto, texto));
            log.warn("""

                    ===== E-MAIL (modo de teste) =====
                    Para: {}
                    Assunto: {}
                    {}
                    ==================================""", para, assunto, texto);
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
            log.info("E-mail \"{}\" enviado para {}", assunto, para);
        } catch (Exception e) {
            log.error("Falha ao enviar e-mail para {}: {}", para, e.getMessage());
            throw new EnvioIndisponivel("Não conseguimos enviar o e-mail agora. Tente de novo em instantes.");
        }
    }

    @Async
    public void enviarEmSegundoPlano(String para, String assunto, String texto, String html) {
        try {
            enviar(para, assunto, texto, html);
        } catch (Exception e) {
            log.warn("Aviso por e-mail não enviado para {}: {}", para, e.getMessage());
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
