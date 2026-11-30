package br.com.faro.servico;

import br.com.faro.dominio.*;
import br.com.faro.imagem.CaracteristicasPelagem;
import br.com.faro.imagem.Embedder;
import br.com.faro.imagem.ExtratorCaracteristicas;
import br.com.faro.imagem.VetorAparencia;
import br.com.faro.match.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/** Cadastro de relatos e matching nos dois sentidos (perdido -> encontrados, encontrado -> perdidos). */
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

    public RelatoService(RelatoRepository relatos, MatchRepository matches, ArmazenamentoFotos fotos,
                         ExtratorCaracteristicas extrator, Embedder embedder, MotorMatch motor,
                         ConfigMatch cfg, NotificacaoService notificacoes) {
        this.relatos = relatos;
        this.matches = matches;
        this.fotos = fotos;
        this.extrator = extrator;
        this.embedder = embedder;
        this.motor = motor;
        this.cfg = cfg;
        this.notificacoes = notificacoes;
    }

    public record Cadastro(Relato relato, List<Match> matches) {}

    @Transactional
    public Cadastro cadastrar(NovoRelato novo) throws IOException {
        ArmazenamentoFotos.FotoSalva foto = fotos.salvar(novo.foto());
        CaracteristicasPelagem car = extrator.extrair(foto.imagem());

        Relato r = new Relato();
        r.setTipo(novo.tipo());
        r.setEspecie(novo.especie() == null ? Especie.DESCONHECIDO : novo.especie());
        r.setPorte(novo.porte());
        r.setSituacao(novo.tipo() == TipoRelato.ENCONTRADO ? novo.situacao() : null);
        r.setNomePet(novo.tipo() == TipoRelato.PERDIDO ? novo.nomePet() : null);   // nome só faz sentido para o tutor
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
        r = relatos.save(r);

        return new Cadastro(r, procurarMatches(r));
    }

    /** Roda o motor para um relato, grava os pares novos e dispara os avisos. */
    @Transactional
    public List<Match> procurarMatches(Relato r) {
        // Para um encontrado, o raio de cada perdido pode chegar a 30 km: busca na caixa maior.
        double raioBusca = r.getTipo() == TipoRelato.PERDIDO ? r.getRaioKm() : 30.0;
        Geo.Caixa cx = Geo.caixa(r.getLatitude(), r.getLongitude(), raioBusca);
        List<PerfilRelato> candidatos = relatos.buscarAtivosNaCaixa(r.getTipo().oposto(),
                cx.latMin(), cx.latMax(), cx.lonMin(), cx.lonMax()).stream().map(PerfilRelato::de).toList();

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

    public List<Relato> recentes(TipoRelato tipo) {
        return tipo == null
                ? relatos.findTop50ByStatusOrderByCriadoEmDesc(StatusRelato.ATIVO)
                : relatos.findTop50ByTipoAndStatusOrderByCriadoEmDesc(tipo, StatusRelato.ATIVO);
    }

    public List<Match> matchesDe(Long relatoId) {
        buscar(relatoId);
        return matches.buscarPorRelato(relatoId);
    }

    public Match buscarMatch(Long id) {
        return matches.findById(id).orElseThrow(() -> new NoSuchElementException("Match " + id + " não existe"));
    }

    public enum Resposta { E_MEU, TALVEZ, NAO_E }

    @Transactional
    public Match responder(Long matchId, Resposta resposta) {
        Match m = buscarMatch(matchId);
        m.setStatus(switch (resposta) {
            case E_MEU -> StatusMatch.CONFIRMADO;
            case TALVEZ -> StatusMatch.TALVEZ;
            case NAO_E -> StatusMatch.DESCARTADO;
        });
        m.setRespondidoEm(Instant.now());
        if (resposta == Resposta.E_MEU) {
            // Reencontro: os dois casos saem do mapa e param de gerar matches.
            m.getPerdido().setStatus(StatusRelato.REENCONTRADO);
            m.getEncontrado().setStatus(StatusRelato.REENCONTRADO);
        }
        if (resposta != Resposta.NAO_E) notificacoes.avisarLocalizador(m);
        return m;
    }

    @Transactional
    public Relato encerrar(Long id, boolean reencontrado) {
        Relato r = buscar(id);
        r.setStatus(reencontrado ? StatusRelato.REENCONTRADO : StatusRelato.ENCERRADO);
        return r;
    }

    public byte[] foto(Long id) throws IOException {
        return fotos.ler(buscar(id).getCaminhoFoto());
    }
}
