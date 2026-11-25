package br.com.faro.servico;

import br.com.faro.dominio.*;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Regras de aviso da especificação: no máximo 5 avisos por caso a cada 24 h; um avistamento
 * "estou com ele" sempre avisa (o animal está seguro e alguém espera).
 */
@Service
public class NotificacaoService {

    static final int MAX_AVISOS_POR_CASO_24H = 5;

    private final NotificacaoRepository repo;
    private final CanalNotificacao canal;

    public NotificacaoService(NotificacaoRepository repo, CanalNotificacao canal) {
        this.repo = repo;
        this.canal = canal;
    }

    /** Avisa o tutor do pet perdido sobre um match. Devolve true se o aviso saiu. */
    public boolean avisarTutor(Match m) {
        Relato perdido = m.getPerdido();
        Relato encontrado = m.getEncontrado();
        boolean urgente = encontrado.getSituacao() == Situacao.ESTOU_COM_ELE;
        long recentes = repo.countByRelatoIdAndEnviadaEmAfter(perdido.getId(), Instant.now().minus(Duration.ofHours(24)));
        if (!urgente && recentes >= MAX_AVISOS_POR_CASO_24H) return false;

        String nome = perdido.getNomePet() != null && !perdido.getNomePet().isBlank() ? perdido.getNomePet() : "seu pet";
        String onde = switch (encontrado.getSituacao() == null ? Situacao.VI_PASSANDO : encontrado.getSituacao()) {
            case ESTOU_COM_ELE -> "Alguém está com um animal";
            case EM_ABRIGO -> "Um animal num abrigo";
            case VI_PASSANDO -> "Um animal";
        };
        String msg = String.format(Locale.forLanguageTag("pt-BR"),
                "%s parecido com %s foi visto a %.1f km. Semelhança de %d%%. Abra o match %d para comparar.",
                onde, nome, m.getDistanciaKm(), Math.round(m.getScore() * 100), m.getId());
        enviar(new Notificacao(perdido.getContato(), perdido.getId(), m.getId(), msg, canal.nome()));
        return true;
    }

    /** Avisa quem encontrou quando o tutor responde "é o meu" ou "talvez". */
    public void avisarLocalizador(Match m) {
        String msg = m.getStatus() == StatusMatch.CONFIRMADO
                ? "O tutor disse que o animal que você registrou é o pet dele. Obrigado! Combine o reencontro pelo app."
                : "O tutor acha que o animal que você registrou pode ser o pet dele. Combine os detalhes pelo app.";
        enviar(new Notificacao(m.getEncontrado().getContato(), m.getEncontrado().getId(), m.getId(), msg, canal.nome()));
    }

    public List<Notificacao> listar(String contato) {
        return repo.findByContatoOrderByEnviadaEmDesc(contato);
    }

    private void enviar(Notificacao n) {
        repo.save(n);
        canal.enviar(n);
    }
}
