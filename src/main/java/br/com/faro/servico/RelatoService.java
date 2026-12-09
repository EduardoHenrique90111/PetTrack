package br.com.faro.servico;

import br.com.faro.dominio.*;
import br.com.faro.imagem.CaracteristicasPelagem;
import br.com.faro.imagem.Embedder;
import br.com.faro.imagem.ExtratorCaracteristicas;
import br.com.faro.imagem.VetorAparencia;
import br.com.faro.match.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class RelatoService {
    private final RelatoRepository relatos;
    private final MatchRepository matches;
    private final ArmazenamentoFotos fotos;
    private final ExtratorCaracteristicas extrator;
    private final Embedder embedder;
    private final MotorMatch motor;
    private final ConfigMatch cfg;
    private final NotificacaoService notificacoes;
    private final ConquistaService conquistas;
    private final ConversaService conversas;

    public RelatoService(RelatoRepository relatos, MatchRepository matches, ArmazenamentoFotos fotos,
                         ExtratorCaracteristicas extrator, Embedder embedder, MotorMatch motor,
                         ConfigMatch cfg, NotificacaoService notificacoes, ConquistaService conquistas,
                         ConversaService conversas) {
        this.relatos = relatos;
        this.matches = matches;
        this.fotos = fotos;
        this.extrator = extrator;
        this.embedder = embedder;
        this.motor = motor;
        this.cfg = cfg;
        this.notificacoes = notificacoes;
        this.conquistas = conquistas;
        this.conversas = conversas;
    }

    public record Cadastro(Relato relato, List<Match> matches) {}

    static final int MAX_RELATOS_POR_DIA = 20;

    @Transactional
    public Cadastro cadastrar(NovoRelato novo) throws IOException {
        if (novo.usuarioId() != null
                && relatos.countByUsuarioIdAndCriadoEmAfter(novo.usuarioId(), Instant.now().minus(Duration.ofDays(1))) >= MAX_RELATOS_POR_DIA) {
            throw new MuitasTentativas("Você já fez muitos registros hoje. Tente de novo amanhã.");
        }
        if (novo.tipo() == TipoRelato.PERDIDO && novo.animalId() != null) {
            Optional<Relato> aberto = relatos.findFirstByAnimalIdAndTipoAndStatusOrderByCriadoEmDesc(
                    novo.animalId(), TipoRelato.PERDIDO, StatusRelato.ATIVO);
            if (aberto.isPresent()) {
                throw new Conflito("Este pet já tem um alerta aberto (" + String.format("#PT-%04d", aberto.get().getId())
                        + "). Abra o alerta para ver as correspondências.");
            }
        }
        ArmazenamentoFotos.FotoSalva foto = fotos.salvar(novo.foto());
        CaracteristicasPelagem car = extrator.extrair(foto.imagem());

        Relato r = new Relato();
        r.setTipo(novo.tipo());
        r.setEspecie(novo.especie() == null ? Especie.DESCONHECIDO : novo.especie());
        r.setPorte(novo.porte());
        r.setSituacao(novo.tipo() == TipoRelato.ENCONTRADO ? novo.situacao() : null);
        r.setNomePet(novo.tipo() == TipoRelato.PERDIDO ? novo.nomePet() : null);
        r.setDescricao(novo.descricao());
        r.setContato(novo.contato());
        r.setLatitude(novo.latitude());
        r.setLongitude(novo.longitude());
        r.setRaioKm(novo.raioKm() == null ? cfg.raioPadraoKm() : novo.raioKm());
        r.setVistoEm(novo.vistoEm() == null ? Instant.now() : novo.vistoEm());
        r.setCaminhoFoto(foto.nome());
        r.setCoresPrincipais(String.join(",", car.coresPrincipais()));
        r.setPadrao(car.padrao());
        r.setAssinaturaCor(car.assinaturaCor());
        VetorAparencia vetor = embedder.gerarComModelo(foto.imagem());
        r.setEmbedding(vetor.valores());
        r.setModeloEmbedding(vetor.modelo());
        r.setUsuarioId(novo.usuarioId());
        r.setAnimalId(novo.tipo() == TipoRelato.PERDIDO ? novo.animalId() : null);
        r = relatos.save(r);
        conquistas.registrar(novo.usuarioId(), r.ehAvistamento() ? TipoAtividade.AVISTAMENTO : TipoAtividade.RELATO, r.getId());

        return new Cadastro(r, procurarMatches(r));
    }

    @Transactional
    public List<Match> procurarMatches(Relato r) {
        double raioBusca = r.getTipo() == TipoRelato.PERDIDO ? r.getRaioKm() : 30.0;
        Geo.Caixa cx = Geo.caixa(r.getLatitude(), r.getLongitude(), raioBusca);
        List<PerfilRelato> candidatos = relatos.buscarAtivosNaCaixa(r.getTipo().oposto(),
                cx.latMin(), cx.latMax(), cx.lonMin(), cx.lonMax()).stream()
                // Não compara a pessoa com ela mesma (ex.: quem perdeu e depois registrou um avistamento).
                .filter(c -> r.getUsuarioId() == null || !r.getUsuarioId().equals(c.getUsuarioId()))
                .map(PerfilRelato::de).toList();

        List<Match> novos = new ArrayList<>();
        for (ResultadoMatch res : motor.buscar(PerfilRelato.de(r), candidatos)) {
            Relato outro = relatos.getReferenceById(res.candidato().id());
            Relato perdido = r.getTipo() == TipoRelato.PERDIDO ? r : outro;
            Relato encontrado = r.getTipo() == TipoRelato.PERDIDO ? outro : r;
            if (matches.findByPerdidoIdAndEncontradoId(perdido.getId(), encontrado.getId()).isPresent()) continue;

            Match m = new Match();
            m.setPerdido(perdido);
            m.setEncontrado(encontrado);
            m.setScore(res.score());
            m.setScoreVisual(res.visual());
            m.setScoreCor(res.cor());
            m.setScoreAtributos(res.atributos());
            m.setScoreProximidade(res.proximidade());
            m.setScoreTempo(res.tempo());
            m.setDistanciaKm(res.distanciaKm());
            m = matches.save(m);
            if (res.notificar() && notificacoes.avisarTutor(m)) {
                m.setStatus(StatusMatch.NOTIFICADO);
            }
            novos.add(m);
        }
        return novos;
    }

    public Relato buscar(Long id) {
        return relatos.findById(id).orElseThrow(() -> new NoSuchElementException("Relato " + id + " não existe"));
    }

    public Relato buscarVisivel(Long id, Usuario u) {
        Relato r = buscar(id);
        if (r.getStatus() == StatusRelato.REMOVIDO && !r.pertenceA(u) && (u == null || !u.isModerador())) {
            throw new NoSuchElementException("Relato " + id + " não existe");
        }
        return r;
    }

    public List<Relato> recentes(TipoRelato tipo) {
        return tipo == null
                ? relatos.findTop50ByStatusOrderByCriadoEmDesc(StatusRelato.ATIVO)
                : relatos.findTop50ByTipoAndStatusOrderByCriadoEmDesc(tipo, StatusRelato.ATIVO);
    }

    /**
     * Relatos cujo ponto PÚBLICO cai na área pedida. Filtrar pelo ponto real permitiria descobrir
     * o local exato de um relato privado pedindo caixinhas cada vez menores.
     */
    public List<Relato> naArea(double latMin, double latMax, double lonMin, double lonMax, int limite) {
        int max = Math.max(1, Math.min(limite, 300));
        double margemLat = Math.toDegrees(Geo.CELULA_PRIVADA_METROS / 1000.0 / Geo.RAIO_TERRA_KM);
        double margemLon = margemLat / Math.max(Math.cos(Math.toRadians((latMin + latMax) / 2)), 0.1);
        return relatos.buscarAtivosNaArea(latMin - margemLat, latMax + margemLat, lonMin - margemLon, lonMax + margemLon,
                        PageRequest.of(0, Math.min(max * 2, 600))).stream()
                .filter(r -> {
                    double[] p = LocalPublico.ponto(r);
                    return p[0] >= latMin && p[0] <= latMax && p[1] >= lonMin && p[1] <= lonMax;
                })
                .limit(max)
                .toList();
    }

    public List<Relato> doUsuario(Long usuarioId) {
        return relatos.findTop50ByUsuarioIdOrderByCriadoEmDesc(usuarioId);
    }

    public List<Match> matchesDe(Long relatoId) {
        buscar(relatoId);
        return matches.buscarPorRelato(relatoId).stream()
                .filter(m -> m.getPerdido().getStatus() != StatusRelato.REMOVIDO && m.getEncontrado().getStatus() != StatusRelato.REMOVIDO)
                .toList();
    }

    public Match buscarMatch(Long id) {
        return matches.findById(id).orElseThrow(() -> new NoSuchElementException("Match " + id + " não existe"));
    }

    public Match buscarMatchVisivel(Long id, Usuario u) {
        Match m = buscarMatch(id);
        boolean removido = m.getPerdido().getStatus() == StatusRelato.REMOVIDO || m.getEncontrado().getStatus() == StatusRelato.REMOVIDO;
        if (removido && (u == null || !u.isModerador())) throw new NoSuchElementException("Match " + id + " não existe");
        return m;
    }

    public enum Resposta { E_MEU, TALVEZ, NAO_E }

    public record Respondido(Match match, Long conversaId) {}

    @Transactional
    public Respondido responder(Long matchId, Resposta resposta, Usuario quem) {
        Match m = buscarMatch(matchId);
        if (!m.getPerdido().pertenceA(quem) && !quem.isModerador()) {
            throw new SemPermissao("Só o tutor deste pet pode responder.");
        }
        if (m.getPerdido().getStatus() == StatusRelato.REMOVIDO || m.getEncontrado().getStatus() == StatusRelato.REMOVIDO) {
            throw new NoSuchElementException("Este registro foi removido pela moderação.");
        }
        if (m.getStatus() == StatusMatch.CONFIRMADO) {
            throw new Conflito("Você já confirmou que este animal é o seu pet.");
        }
        m.setStatus(switch (resposta) {
            case E_MEU -> StatusMatch.CONFIRMADO;
            case TALVEZ -> StatusMatch.TALVEZ;
            case NAO_E -> StatusMatch.DESCARTADO;
        });
        m.setRespondidoEm(Instant.now());
        if (resposta == Resposta.E_MEU) {
            m.getPerdido().setStatus(StatusRelato.REENCONTRADO);
            m.getEncontrado().setStatus(StatusRelato.REENCONTRADO);
            conquistas.registrar(m.getPerdido().getUsuarioId(), TipoAtividade.REENCONTRO, m.getPerdido().getId());
            conquistas.registrar(m.getEncontrado().getUsuarioId(), TipoAtividade.REENCONTRO, m.getEncontrado().getId());
        }
        Long conversaId = null;
        if (resposta != Resposta.NAO_E) {
            conversaId = conversas.abrirParaMatch(m).map(Conversa::getId).orElse(null);
            notificacoes.avisarLocalizador(m, conversaId);
        }
        return new Respondido(m, conversaId);
    }

    @Transactional
    public Relato encerrar(Long id, boolean reencontrado, Usuario quem) {
        Relato r = buscar(id);
        if (!r.pertenceA(quem) && !quem.isModerador()) {
            throw new SemPermissao("Só quem publicou pode encerrar este registro.");
        }
        if (r.getStatus() != StatusRelato.ATIVO) return r;
        r.setStatus(reencontrado ? StatusRelato.REENCONTRADO : StatusRelato.ENCERRADO);
        if (reencontrado && r.getTipo() == TipoRelato.PERDIDO) {
            conquistas.registrar(r.getUsuarioId(), TipoAtividade.REENCONTRO, r.getId());
        }
        return r;
    }

    public byte[] foto(Long id) throws IOException {
        Relato r = buscar(id);
        if (r.getStatus() == StatusRelato.REMOVIDO) throw new NoSuchElementException("Relato " + id + " não existe");
        return fotos.ler(r.getCaminhoFoto());
    }

    public Optional<Relato> porId(Long id) {
        return relatos.findById(id);
    }
}
