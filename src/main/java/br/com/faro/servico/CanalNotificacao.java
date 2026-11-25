package br.com.faro.servico;

import br.com.faro.dominio.Notificacao;

/** Adaptador de envio (push via FCM/APNs, e-mail, SMS/WhatsApp). */
public interface CanalNotificacao {
    String nome();
    void enviar(Notificacao n);
}
