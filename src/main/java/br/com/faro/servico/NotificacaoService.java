package br.com.faro.servico;

import br.com.faro.dominio.*;
import br.com.faro.match.ConfigMatch;
import br.com.faro.match.LocalPublico;
import br.com.faro.match.NivelSemelhanca;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class NotificacaoService {
    static final int MAX_AVISOS_POR_CASO_24H = 5;

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final NotificacaoRepository repo;
    private final CanalNotificacao canal;
    private final ConfigMatch cfg;
    private final EnvioEmail envio;
    private final ModelosEmail modelos;

    public NotificacaoService(NotificacaoRepository repo, CanalNotificacao canal, ConfigMatch cfg,
                              EnvioEmail envio, ModelosEmail modelos) {
        this.repo = repo;
        this.canal = canal;
        this.cfg = cfg;
        this.envio = envio;
        this.modelos = modelos;
    }

    public boolean avisarTutor(Match m) {
        Relato perdido = m.getPerdido();
        Relato encontrado = m.getEncontrado();
        boolean urgente = encontrado.getSituacao() == Situacao.ESTOU_COM_ELE;
        long recentes = repo.countByRelatoIdAndEnviadaEmAfter(perdido.getId(), Instant.now().minus(Duration.ofHours(24)));
        if (!urgente && recentes >= MAX_AVISOS_POR_CASO_24H) return false;

        String nome = perdido.getNomePet() != null && !perdido.getNomePet().isBlank() ? perdido.getNomePet() : "seu pet";
        String parecido = NivelSemelhanca.de(m.getScore(), cfg).texto();
        String km = String.format(PT_BR, "%.1f", LocalPublico.distanciaKm(perdido, encontrado));
        String onde = switch (encontrado.getSituacao() == null ? Situacao.VI_PASSANDO : encontrado.getSituacao()) {
            case ESTOU_COM_ELE -> String.format("Alguém está com um animal %s com %s, a cerca de %s km.", parecido, nome, km);
            case EM_ABRIGO -> String.format("Um animal %s com %s está num abrigo a cerca de %s km.", parecido, nome, km);
            case VI_PASSANDO -> String.format("Um animal %s com %s foi visto a cerca de %s km.", parecido, nome, km);
        };
        String msg = onde + " Só você pode confirmar se é ele: abra o match " + m.getId() + " e compare as fotos.";
        Notificacao n = new Notificacao(perdido.getContato(), perdido.getId(), m.getId(), msg, canal.nome());
        n.setUsuarioId(perdido.getUsuarioId());
        enviar(n, "buscar/" + perdido.getId(), true);
        return true;
    }

    public void avisarLocalizador(Match m, Long conversaId) {
        String conversa = conversaId != null
                ? " O tutor abriu uma conversa com você no PetTrack: combinem o reencontro por lá."
                : " Combine o reencontro pelo PetTrack.";
        String msg = m.getStatus() == StatusMatch.CONFIRMADO
                ? "O tutor disse que o animal que você registrou é o pet dele. Obrigado!" + conversa
                : "O tutor acha que o animal que você registrou pode ser o pet dele." + conversa;
        Notificacao n = new Notificacao(m.getEncontrado().getContato(), m.getEncontrado().getId(), m.getId(), msg, canal.nome());
        n.setUsuarioId(m.getEncontrado().getUsuarioId());
        n.setConversaId(conversaId);
        enviar(n, conversaId != null ? "conversas/" + conversaId : "buscar/" + m.getEncontrado().getId(), true);
    }

    public void avisarUsuario(Usuario destino, Long relatoId, Long matchId, Long conversaId, String mensagem,
                              String caminho, boolean porEmail) {
        Notificacao n = new Notificacao(destino.getEmail(), relatoId, matchId, limitar(mensagem), canal.nome());
        n.setUsuarioId(destino.getId());
        n.setConversaId(conversaId);
        enviar(n, caminho, porEmail);
    }

    @Transactional(readOnly = true)
    public List<Notificacao> listar(Long usuarioId) {
        return repo.findTop50ByUsuarioIdOrderByEnviadaEmDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public long naoLidas(Long usuarioId) {
        return repo.countByUsuarioIdAndLidaFalse(usuarioId);
    }

    @Transactional
    public void marcarLidas(Long usuarioId) {
        repo.marcarLidas(usuarioId);
    }

    private void enviar(Notificacao n, String caminho, boolean porEmail) {
        repo.save(n);
        canal.enviar(n);
        if (porEmail && n.getContato() != null && n.getContato().contains("@")) {
            String assunto = n.getConversaId() != null ? "PetTrack: nova mensagem"
                    : n.getMatchId() != null ? "PetTrack: um animal parecido apareceu" : "PetTrack: novo aviso";
            ModelosEmail.Email e = modelos.aviso(assunto, n.getMensagem(), caminho);
            envio.enviarEmSegundoPlano(n.getContato(), e.assunto(), e.texto(), e.html());
        }
    }

    private static String limitar(String s) {
        return s.length() > 500 ? s.substring(0, 497) + "..." : s;
    }
}
