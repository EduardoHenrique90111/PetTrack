package br.com.faro.servico;

import br.com.faro.dominio.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ConquistaService {
    static final long[] LIMIARES = {0, 150, 400, 750, 1200, 1750, 2400, 3150, 4000, 5000};
    static final String[] TITULOS = {"Primeiros passos", "Vizinho atento", "Olhar treinado", "Faro aguçado", "Sentinela",
            "Guardião da vila", "Protetor do bairro", "Guardião sênior", "Herói da cidade", "Lenda do PetTrack"};
    static final int MAX_COMPARACOES_POR_DIA = 10;
    static final int TAMANHO_RANKING = 10;

    public record Nivel(int nivel, String titulo, String proximoTitulo, long xp, long inicioNivel, long proximoNivel) {}

    public record Medalha(String id, String nome, String descricao, String icone, long atual, long meta, boolean conquistada) {}

    public record Progresso(Nivel nivel, int sequencia, int melhorSequencia, Map<String, Long> contagens,
                            List<Medalha> medalhas, Map<String, Integer> pontos) {}

    public record PosicaoRanking(int posicao, String nome, int nivel, String titulo, long xp, boolean eu, String fotoUrl) {}

    public record Ranking(String escopo, String periodo, List<PosicaoRanking> itens) {}

    private final AtividadeRepository atividades;
    private final UsuarioRepository usuarios;
    private final ZoneId fuso;

    public ConquistaService(AtividadeRepository atividades, UsuarioRepository usuarios,
                            @Value("${pettrack.fuso:America/Sao_Paulo}") String fuso) {
        this.atividades = atividades;
        this.usuarios = usuarios;
        this.fuso = ZoneId.of(fuso);
    }

    @Transactional
    public void registrar(Long usuarioId, TipoAtividade tipo, Long referenciaId) {
        if (usuarioId == null) return;
        if (referenciaId != null && atividades.existsByUsuarioIdAndTipoAndReferenciaId(usuarioId, tipo, referenciaId)) return;
        if (tipo == TipoAtividade.COMPARACAO
                && atividades.countByUsuarioIdAndTipoAndCriadaEmAfter(usuarioId, tipo, inicioDoDia()) >= MAX_COMPARACOES_POR_DIA) {
            return;
        }
        atividades.save(new Atividade(usuarioId, tipo, referenciaId));
    }

    public static Nivel nivel(long xp) {
        int i = 0;
        while (i + 1 < LIMIARES.length && xp >= LIMIARES[i + 1]) i++;
        long inicio = LIMIARES[i];
        long proximo;
        if (i + 1 < LIMIARES.length) {
            proximo = LIMIARES[i + 1];
        } else {
            long extra = (xp - LIMIARES[LIMIARES.length - 1]) / 1000;
            i += (int) extra;
            inicio = LIMIARES[LIMIARES.length - 1] + extra * 1000;
            proximo = inicio + 1000;
        }
        String titulo = TITULOS[Math.min(i, TITULOS.length - 1)];
        String proximoTitulo = TITULOS[Math.min(i + 1, TITULOS.length - 1)];
        return new Nivel(i + 1, titulo, proximoTitulo, xp, inicio, proximo);
    }

    @Transactional(readOnly = true)
    public Progresso progresso(Long usuarioId) {
        List<Atividade> lista = atividades.findByUsuarioIdOrderByCriadaEmDesc(usuarioId);
        long xp = lista.stream().mapToLong(Atividade::getPontos).sum();
        Map<TipoAtividade, Long> porTipo = lista.stream()
                .collect(Collectors.groupingBy(Atividade::getTipo, () -> new EnumMap<>(TipoAtividade.class), Collectors.counting()));
        Set<LocalDate> dias = lista.stream().map(a -> LocalDate.ofInstant(a.getCriadaEm(), fuso)).collect(Collectors.toSet());
        int sequencia = sequenciaAtual(dias);
        int melhor = Math.max(sequencia, melhorSequencia(dias));

        long relatos = porTipo.getOrDefault(TipoAtividade.RELATO, 0L);
        long avistamentos = porTipo.getOrDefault(TipoAtividade.AVISTAMENTO, 0L);
        long comparacoes = porTipo.getOrDefault(TipoAtividade.COMPARACAO, 0L);
        long reencontros = porTipo.getOrDefault(TipoAtividade.REENCONTRO, 0L);
        long pets = porTipo.getOrDefault(TipoAtividade.PET, 0L);
        long denuncias = porTipo.getOrDefault(TipoAtividade.DENUNCIA_ACEITA, 0L);

        Map<String, Long> contagens = new LinkedHashMap<>();
        contagens.put("relatos", relatos);
        contagens.put("avistamentos", avistamentos);
        contagens.put("comparacoes", comparacoes);
        contagens.put("reencontros", reencontros);
        contagens.put("pets", pets);
        contagens.put("denunciasAceitas", denuncias);

        List<Medalha> medalhas = List.of(
                medalha("olhar-atento", "Olhar Atento", "Primeiro avistamento registrado na plataforma.", "olho", avistamentos, 1),
                medalha("anjo-da-guarda", "Anjo da Guarda", "Ajudou a reunir um animal perdido com seu tutor.", "coracao", reencontros, 1),
                medalha("detetive-visual", "Detetive Visual", "Fez 5 comparações por fotografia.", "camera", comparacoes, 5),
                medalha("primeiro-alerta", "Primeiro Alerta", "Publicou o primeiro relato de pet perdido ou encontrado.", "sino", relatos, 1),
                medalha("tutor-prevenido", "Tutor Prevenido", "Cadastrou um pet com foto e ficha.", "pata", pets, 1),
                medalha("heroi-da-cidade", "Herói da Cidade", "Participou de 5 reencontros confirmados.", "trofeu", reencontros, 5),
                medalha("guardiao", "Guardião da Comunidade", "Teve uma denúncia confirmada pela moderação.", "escudo", denuncias, 1),
                medalha("patrulha-mensal", "Patrulha Mensal", "Manteve 30 dias seguidos de atividade.", "fogo", melhor, 30));

        Map<String, Integer> pontos = new LinkedHashMap<>();
        for (TipoAtividade t : TipoAtividade.values()) pontos.put(t.name(), t.pontos());
        return new Progresso(nivel(xp), sequencia, melhor, contagens, medalhas, pontos);
    }

    @Transactional(readOnly = true)
    public Ranking ranking(Usuario eu) {
        Instant desde = LocalDate.now(fuso).withDayOfMonth(1).atStartOfDay(fuso).toInstant();
        String bairro = eu.getBairro() == null || eu.getBairro().isBlank() ? null : eu.getBairro().trim().toLowerCase(Locale.ROOT);
        List<Object[]> linhas = bairro == null ? atividades.rankingGeral(desde) : atividades.rankingDoBairro(desde, bairro);

        List<Long> ids = new ArrayList<>();
        Map<Long, Long> doMes = new HashMap<>();
        int minhaPosicao = -1;
        for (int i = 0; i < linhas.size(); i++) {
            Long id = ((Number) linhas.get(i)[0]).longValue();
            if (id.equals(eu.getId())) minhaPosicao = i + 1;
            if (i < TAMANHO_RANKING || id.equals(eu.getId())) {
                ids.add(id);
                doMes.put(id, ((Number) linhas.get(i)[1]).longValue());
            }
        }
        if (minhaPosicao < 0) {
            ids.add(eu.getId());
            doMes.put(eu.getId(), 0L);
            minhaPosicao = linhas.size() + 1;
        }

        Map<Long, Long> totais = new HashMap<>();
        for (Object[] l : atividades.somarPontosDe(ids)) totais.put(((Number) l[0]).longValue(), ((Number) l[1]).longValue());
        Map<Long, Usuario> pessoas = usuarios.findAllById(ids).stream().collect(Collectors.toMap(Usuario::getId, u -> u));

        List<PosicaoRanking> itens = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Long id = ids.get(i);
            boolean souEu = id.equals(eu.getId());
            int posicao = souEu ? minhaPosicao : i + 1;
            Usuario u = pessoas.get(id);
            Nivel n = nivel(totais.getOrDefault(id, 0L));
            String nome = u == null ? "Vizinho" : u.nomePublico();
            itens.add(new PosicaoRanking(posicao, nome, n.nivel(), n.titulo(), doMes.getOrDefault(id, 0L), souEu,
                    u == null ? null : u.fotoUrl()));
        }
        itens.sort(Comparator.comparingInt(PosicaoRanking::posicao));
        String escopo = bairro == null ? "Geral" : eu.getBairro().trim();
        return new Ranking(escopo, "Este mês", itens);
    }

    private Medalha medalha(String id, String nome, String descricao, String icone, long atual, long meta) {
        return new Medalha(id, nome, descricao, icone, Math.min(atual, meta), meta, atual >= meta);
    }

    private int sequenciaAtual(Set<LocalDate> dias) {
        LocalDate d = LocalDate.now(fuso);
        if (!dias.contains(d)) d = d.minusDays(1);
        int n = 0;
        while (dias.contains(d)) {
            n++;
            d = d.minusDays(1);
        }
        return n;
    }

    private static int melhorSequencia(Set<LocalDate> dias) {
        int melhor = 0;
        for (LocalDate d : dias) {
            if (dias.contains(d.minusDays(1))) continue;
            int n = 0;
            while (dias.contains(d.plusDays(n))) n++;
            melhor = Math.max(melhor, n);
        }
        return melhor;
    }

    private Instant inicioDoDia() {
        return LocalDate.now(fuso).atStartOfDay(fuso).toInstant();
    }
}
