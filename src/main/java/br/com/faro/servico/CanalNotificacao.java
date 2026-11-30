package br.com.faro.servico;

import br.com.faro.dominio.Notificacao;

public interface CanalNotificacao {
    String nome();
    void enviar(Notificacao n);
}
