package br.com.faro.servico;

import br.com.faro.dominio.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class ConversaService {
    static final Duration INTERVALO_AVISO = Duration.ofMinutes(30);
    static final int MAX_TEXTO = 1000;

    public record Resumo(Long id, Long matchId, boolean souTutor, String outroNome, String petNome, String fotoUrl,
                         StatusMatch statusMatch, String ultimaMensagem, Instant ultimaEm, long naoLidas,
                         String outroFotoUrl) {}

    public record Item(Long id, boolean minha, String texto, Instant enviadaEm) {}

    public record Detalhe(Resumo conversa, List<Item> mensagens) {}

    private final ConversaRepository conversas;
    private final MensagemRepository mensagens;
    private final MatchRepository matches;
    private final UsuarioRepository usuarios;
    private final NotificacaoRepository avisos;
    private final NotificacaoService notificacoes;

    public ConversaService(ConversaRepository conversas, MensagemRepository mensagens, MatchRepository matches,
                           UsuarioRepository usuarios, NotificacaoRepository avisos, NotificacaoService notificacoes) {
        this.conversas = conversas;
        this.mensagens = mensagens;
        this.matches = matches;
        this.usuarios = usuarios;
        this.avisos = avisos;
        this.notificacoes = notificacoes;
    }

    @Transactional
    public Optional<Conversa> abrirParaMatch(Match m) {
        Long tutor = m.getPerdido().getUsuarioId();
        Long localizador = m.getEncontrado().getUsuarioId();
        if (tutor == null || localizador == null || tutor.equals(localizador)) return Optional.empty();
        return Optional.of(conversas.findByMatchId(m.getId())
                .orElseGet(() -> conversas.save(new Conversa(m.getId(), tutor, localizador))));
    }

    @Transactional(readOnly = true)
    public List<Resumo> listar(Long usuarioId) {
        return conversas.doUsuario(usuarioId).stream().map(c -> resumo(c, usuarioId)).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Long> idDoMatch(Long usuarioId, Long matchId) {
        return conversas.findByMatchId(matchId).filter(c -> c.participa(usuarioId)).map(Conversa::getId);
    }

    @Transactional
    public Detalhe abrir(Long usuarioId, Long id) {
        Conversa c = participante(usuarioId, id);
        mensagens.marcarLidas(id, usuarioId);
        List<Item> itens = mensagens.findByConversaIdOrderByEnviadaEmAsc(id).stream()
                .map(m -> item(m, usuarioId)).toList();
        return new Detalhe(resumo(c, usuarioId), itens);
    }

    @Transactional
    public Item enviar(Long usuarioId, Long id, String texto) {
        String t = texto == null ? "" : texto.strip();
        if (t.isEmpty()) throw new IllegalArgumentException("Escreva uma mensagem.");
        if (t.length() > MAX_TEXTO) throw new IllegalArgumentException("A mensagem pode ter até " + MAX_TEXTO + " caracteres.");
        Conversa c = participante(usuarioId, id);
        Mensagem m = mensagens.save(new Mensagem(id, usuarioId, t));
        Instant agora = Instant.now();
        c.setAtualizadaEm(agora);

        Long outroId = c.outro(usuarioId);
        boolean avisadoHaPouco = avisos.countByUsuarioIdAndConversaIdAndEnviadaEmAfter(outroId, id, agora.minus(INTERVALO_AVISO)) > 0;
        if (!avisadoHaPouco) {
            Usuario outro = usuarios.findById(outroId).orElseThrow();
            String autor = usuarios.findById(usuarioId).map(Usuario::nomePublico).orElse("Alguém");
            String trecho = t.length() > 120 ? t.substring(0, 117) + "..." : t;
            notificacoes.avisarUsuario(outro, null, c.getMatchId(), id,
                    autor + " mandou uma mensagem no PetTrack: \"" + trecho + "\"", "conversas/" + id, true);
        }
        return item(m, usuarioId);
    }

    private Conversa participante(Long usuarioId, Long id) {
        return conversas.findById(id).filter(c -> c.participa(usuarioId))
                .orElseThrow(() -> new NoSuchElementException("Conversa não encontrada."));
    }

    private Resumo resumo(Conversa c, Long usuarioId) {
        Match m = matches.findById(c.getMatchId()).orElse(null);
        Optional<Usuario> outroUsuario = usuarios.findById(c.outro(usuarioId));
        String outro = outroUsuario.map(Usuario::nomePublico).orElse("Vizinho");
        String pet = m != null && m.getPerdido().getNomePet() != null ? m.getPerdido().getNomePet() : "pet";
        String foto = m != null ? "/api/relatos/" + m.getEncontrado().getId() + "/foto" : null;
        Optional<Mensagem> ultima = mensagens.findFirstByConversaIdOrderByEnviadaEmDesc(c.getId());
        return new Resumo(c.getId(), c.getMatchId(), c.getTutorId().equals(usuarioId), outro, pet, foto,
                m == null ? null : m.getStatus(),
                ultima.map(Mensagem::getTexto).orElse(null),
                ultima.map(Mensagem::getEnviadaEm).orElse(c.getCriadaEm()),
                mensagens.countByConversaIdAndAutorIdNotAndLidaFalse(c.getId(), usuarioId),
                outroUsuario.map(Usuario::fotoUrl).orElse(null));
    }

    private static Item item(Mensagem m, Long usuarioId) {
        return new Item(m.getId(), m.getAutorId().equals(usuarioId), m.getTexto(), m.getEnviadaEm());
    }
}
