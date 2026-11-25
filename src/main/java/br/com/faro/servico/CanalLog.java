package br.com.faro.servico;

import br.com.faro.dominio.Notificacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Canal de desenvolvimento: só registra no log. A notificação também fica salva no banco. */
@Component
public class CanalLog implements CanalNotificacao {

    private static final Logger log = LoggerFactory.getLogger(CanalLog.class);

    @Override
    public String nome() {
        return "app";
    }

    @Override
    public void enviar(Notificacao n) {
        log.info("[aviso para {}] {}", n.getContato(), n.getMensagem());
    }
}
