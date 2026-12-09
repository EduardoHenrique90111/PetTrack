package br.com.faro.servico;

import br.com.faro.dominio.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ModeracaoService {
    public record ItemFila(Relato relato, String responsavel, long total, Map<MotivoDenuncia, Long> motivos,
                           List<String> detalhes, Instant primeiraEm) {}

    public record Resumo(long usuarios, long usuariosAtivos30d, long casosAbertos, long reencontros, long denunciasPendentes) {}

    public record Ocorrencia(Relato relato, String responsavel, String regiao) {}

    private final DenunciaRepository denuncias;
    private final RelatoRepository relatos;
    private final UsuarioRepository usuarios;
    private final NotificacaoService notificacoes;
    private final ConquistaService conquistas;

    public ModeracaoService(DenunciaRepository denuncias, RelatoRepository relatos, UsuarioRepository usuarios,
                            NotificacaoService notificacoes, ConquistaService conquistas) {
        this.denuncias = denuncias;
        this.relatos = relatos;
        this.usuarios = usuarios;
        this.notificacoes = notificacoes;
        this.conquistas = conquistas;
    }

    public static void exigirModerador(Usuario u) {
        if (u == null || !u.isModerador()) throw new SemPermissao("Só moderadores podem fazer isso.");
    }

    @Transactional
    public Denuncia denunciar(Usuario autor, Long relatoId, MotivoDenuncia motivo, String detalhe) {
        Relato r = relatos.findById(relatoId).filter(x -> x.getStatus() != StatusRelato.REMOVIDO)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado."));
        if (r.pertenceA(autor)) throw new IllegalArgumentException("Você não pode denunciar o seu próprio registro.");
        if (motivo == null) throw new IllegalArgumentException("Escolha o motivo da denúncia.");
        if (denuncias.existsByRelatoIdAndAutorId(relatoId, autor.getId())) {
            throw new Conflito("Você já denunciou este registro. A moderação vai analisar.");
        }
        String d = detalhe == null || detalhe.isBlank() ? null : detalhe.strip();
        if (d != null && d.length() > 500) d = d.substring(0, 500);
        return denuncias.save(new Denuncia(relatoId, autor.getId(), motivo, d));
    }

    @Transactional(readOnly = true)
    public List<ItemFila> fila(Usuario moderador) {
        exigirModerador(moderador);
        Map<Long, List<Denuncia>> porRelato = denuncias.findByStatusOrderByCriadaEmAsc(StatusDenuncia.PENDENTE).stream()
                .collect(Collectors.groupingBy(Denuncia::getRelatoId, LinkedHashMap::new, Collectors.toList()));
        List<ItemFila> itens = new ArrayList<>();
        porRelato.forEach((relatoId, lista) -> relatos.findById(relatoId).ifPresent(r -> {
            Map<MotivoDenuncia, Long> motivos = lista.stream()
                    .collect(Collectors.groupingBy(Denuncia::getMotivo, () -> new EnumMap<>(MotivoDenuncia.class), Collectors.counting()));
            List<String> detalhes = lista.stream().map(Denuncia::getDetalhe).filter(Objects::nonNull).limit(3).toList();
            itens.add(new ItemFila(r, responsavel(r), lista.size(), motivos, detalhes, lista.get(0).getCriadaEm()));
        }));
        return itens;
    }

    @Transactional
    public void manter(Usuario moderador, Long relatoId) {
        exigirModerador(moderador);
        List<Denuncia> pendentes = denuncias.findByRelatoIdAndStatus(relatoId, StatusDenuncia.PENDENTE);
        if (pendentes.isEmpty()) throw new NoSuchElementException("Não há denúncias pendentes para este registro.");
        pendentes.forEach(d -> d.resolver(StatusDenuncia.REJEITADA, moderador.getId()));
    }

    @Transactional
    public Relato remover(Usuario moderador, Long relatoId) {
        exigirModerador(moderador);
        Relato r = relatos.findById(relatoId).orElseThrow(() -> new NoSuchElementException("Registro não encontrado."));
        List<Denuncia> pendentes = denuncias.findByRelatoIdAndStatus(relatoId, StatusDenuncia.PENDENTE);
        if (r.getStatus() == StatusRelato.REMOVIDO && pendentes.isEmpty()) return r;
        r.setStatus(StatusRelato.REMOVIDO);
        for (Denuncia d : pendentes) {
            d.resolver(StatusDenuncia.ACEITA, moderador.getId());
            conquistas.registrar(d.getAutorId(), TipoAtividade.DENUNCIA_ACEITA, relatoId);
        }
        if (r.getUsuarioId() != null) {
            String motivo = pendentes.isEmpty() ? "" : " Motivo: " + pendentes.get(0).getMotivo().texto().toLowerCase(Locale.ROOT) + ".";
            usuarios.findById(r.getUsuarioId()).ifPresent(dono -> notificacoes.avisarUsuario(dono, r.getId(), null, null,
                    "Seu registro #PT-" + String.format("%04d", r.getId()) + " foi removido pela moderação após denúncias da comunidade." + motivo,
                    "painel", true));
        }
        return r;
    }

    @Transactional(readOnly = true)
    public Resumo resumo(Usuario moderador) {
        exigirModerador(moderador);
        return new Resumo(usuarios.count(),
                usuarios.countByUltimoAcessoAfter(Instant.now().minus(Duration.ofDays(30))),
                relatos.countByStatus(StatusRelato.ATIVO),
                relatos.countByStatus(StatusRelato.REENCONTRADO),
                denuncias.countByStatus(StatusDenuncia.PENDENTE));
    }

    @Transactional(readOnly = true)
    public List<Ocorrencia> ocorrencias(Usuario moderador, int limite) {
        exigirModerador(moderador);
        List<Relato> lista = relatos.findByOrderByCriadoEmDesc(PageRequest.of(0, Math.max(1, Math.min(limite, 100))));
        Set<Long> ids = lista.stream().map(Relato::getUsuarioId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Usuario> donos = usuarios.findAllById(ids).stream().collect(Collectors.toMap(Usuario::getId, u -> u));
        return lista.stream().map(r -> {
            Usuario u = r.getUsuarioId() == null ? null : donos.get(r.getUsuarioId());
            return new Ocorrencia(r, u == null ? "Sem conta" : u.nomePublico(), u == null || u.getBairro() == null ? "–" : u.getBairro());
        }).toList();
    }

    private String responsavel(Relato r) {
        if (r.getUsuarioId() == null) return "Sem conta";
        return usuarios.findById(r.getUsuarioId()).map(Usuario::nomePublico).orElse("Sem conta");
    }
}
