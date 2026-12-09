package br.com.faro.servico;

import br.com.faro.dominio.Notificacao;
import br.com.faro.seguranca.CifraEmail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CanalLog implements CanalNotificacao {
    private static final Logger log = LoggerFactory.getLogger(CanalLog.class);

    @Override
    public String nome() {
        return "app";
    }

    @Override
    public void enviar(Notificacao n) {
        log.info("[aviso para {}] {}", CifraEmail.mascarar(n.getContato()), n.getMensagem());
    }
}
