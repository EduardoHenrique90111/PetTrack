package br.com.faro.servico;

import br.com.faro.dominio.*;
import br.com.faro.seguranca.CifraEmail;
import br.com.faro.seguranca.Tokens;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AutenticacaoService {
    static final int MINUTOS_CODIGO = 10;
    static final int MAX_TENTATIVAS = 5;
    static final int MAX_CODIGOS_POR_HORA = 5;
    static final Duration ESPERA_REENVIO = Duration.ofSeconds(60);
    static final Duration DURACAO_SESSAO = Duration.ofDays(30);

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    private static final Pattern TEMA = Pattern.compile("^[a-z0-9-]{1,30}$");

    public record Pedido(String email, int minutos, boolean modoTeste, int reenviarEmSegundos) {}

    public record Acesso(String token, Usuario usuario, boolean novo, Instant expiraEm) {}

    private final UsuarioRepository usuarios;
    private final CodigoAcessoRepository codigos;
    private final SessaoRepository sessoes;
    private final RelatoRepository relatos;
    private final NotificacaoRepository notificacoes;
    private final EnvioEmail envio;
    private final ModelosEmail modelos;
    private final Set<String> moderadores;
    private final CifraEmail cifra;

    public AutenticacaoService(UsuarioRepository usuarios, CodigoAcessoRepository codigos, SessaoRepository sessoes,
                               RelatoRepository relatos, NotificacaoRepository notificacoes, EnvioEmail envio,
                               ModelosEmail modelos, @Value("${pettrack.moderadores:}") String moderadores,
                               CifraEmail cifra) {
        this.usuarios = usuarios;
        this.codigos = codigos;
        this.sessoes = sessoes;
        this.relatos = relatos;
        this.notificacoes = notificacoes;
        this.envio = envio;
        this.modelos = modelos;
        this.cifra = cifra;
        this.moderadores = Arrays.stream(moderadores.split("[,;\\s]+"))
                .map(s -> s.trim().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
    }

    @Transactional
    public Pedido solicitarCodigo(String emailBruto, String nome, String bairro) {
        String email = normalizar(emailBruto);
        Usuario u = usuarios.findByEmailHash(cifra.indice(email)).orElseGet(() -> usuarios.save(new Usuario(email)));
        if (!u.isEmailVerificado() || !temTexto(u.getNome())) {
            if (temTexto(nome)) u.setNome(limitar(nome, 80));
            if (temTexto(bairro)) u.setBairro(limitar(bairro, 80));
        }

        Instant agora = Instant.now();
        Optional<CodigoAcesso> ultimo = codigos.findFirstByUsuarioIdOrderByCriadoEmDesc(u.getId());
        if (ultimo.isPresent()) {
            long falta = ESPERA_REENVIO.getSeconds() - Duration.between(ultimo.get().getCriadoEm(), agora).getSeconds();
            if (falta > 0) throw new MuitasTentativas("Espere " + falta + " s para pedir outro código.");
        }
        if (codigos.countByUsuarioIdAndCriadoEmAfter(u.getId(), agora.minus(Duration.ofHours(1))) >= MAX_CODIGOS_POR_HORA) {
            throw new MuitasTentativas("Você pediu muitos códigos. Tente de novo daqui a uma hora.");
        }

        codigos.invalidarAbertos(u.getId());
        String codigo = Tokens.novoCodigo();
        codigos.save(new CodigoAcesso(u.getId(), Tokens.hashDoCodigo(codigo), agora.plus(Duration.ofMinutes(MINUTOS_CODIGO))));
        ModelosEmail.Email e = modelos.codigo(u.getNome(), email, codigo, MINUTOS_CODIGO);
        envio.enviar(email, e.assunto(), e.texto(), e.html());
        return new Pedido(email, MINUTOS_CODIGO, !envio.configurado(), (int) ESPERA_REENVIO.getSeconds());
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public Acesso verificar(String emailBruto, String codigoBruto) {
        String email = normalizar(emailBruto);
        String codigo = codigoBruto == null ? "" : codigoBruto.replaceAll("\\D", "");
        String invalido = "Código inválido ou expirado. Peça um novo código.";
        Usuario u = usuarios.findByEmailHash(cifra.indice(email)).orElseThrow(() -> new IllegalArgumentException(invalido));
        CodigoAcesso c = codigos.findFirstByUsuarioIdAndUsadoFalseOrderByCriadoEmDesc(u.getId())
                .orElseThrow(() -> new IllegalArgumentException(invalido));
        if (c.getExpiraEm().isBefore(Instant.now())) {
            c.setUsado(true);
            throw new IllegalArgumentException("Este código expirou. Peça um novo.");
        }
        if (codigo.length() != 6 || !Tokens.confere(codigo, c.getHash())) {
            c.setTentativas(c.getTentativas() + 1);
            int restam = MAX_TENTATIVAS - c.getTentativas();
            if (restam <= 0) {
                c.setUsado(true);
                throw new IllegalArgumentException("Código errado muitas vezes. Peça um novo código.");
            }
            throw new IllegalArgumentException("Código incorreto. " + (restam == 1 ? "Resta 1 tentativa." : "Restam " + restam + " tentativas."));
        }

        c.setUsado(true);
        boolean novo = !u.isEmailVerificado();
        u.setEmailVerificado(true);
        u.setUltimoAcesso(Instant.now());
        promover(u);
        if (novo) {
            String indice = cifra.indice(email);
            relatos.assumirAntigos(u.getId(), indice);
            notificacoes.assumirAntigas(u.getId(), indice);
        }
        sessoes.apagarVencidas(Instant.now());
        String token = Tokens.novoToken();
        Instant expira = Instant.now().plus(DURACAO_SESSAO);
        sessoes.save(new Sessao(u.getId(), Tokens.sha256(token), expira));
        return new Acesso(token, u, novo, expira);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> usuarioDoToken(String token) {
        if (token == null || token.isBlank() || token.length() > 200) return Optional.empty();
        return sessoes.findByTokenHash(Tokens.sha256(token))
                .filter(s -> s.getExpiraEm().isAfter(Instant.now()))
                .flatMap(s -> usuarios.findById(s.getUsuarioId()))
                .filter(Usuario::isEmailVerificado);
    }

    @Transactional
    public void sair(String token) {
        if (token != null && !token.isBlank()) sessoes.apagarPorToken(Tokens.sha256(token));
    }

    @Transactional
    public Usuario atualizarPerfil(Long usuarioId, String nome, String bairro, String tema) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> new NoSuchElementException("Conta não encontrada"));
        if (nome != null) {
            if (nome.isBlank()) throw new IllegalArgumentException("Informe seu nome.");
            u.setNome(limitar(nome, 80));
        }
        if (bairro != null) u.setBairro(bairro.isBlank() ? null : limitar(bairro, 80));
        if (tema != null) {
            if (!TEMA.matcher(tema).matches()) throw new IllegalArgumentException("Tema inválido.");
            u.setTema(tema);
        }
        return u;
    }

    public boolean emailConfigurado() {
        return envio.configurado();
    }

    private void promover(Usuario u) {
        if (u.isModerador()) return;
        boolean listado = moderadores.contains(u.getEmail());
        boolean primeiro = moderadores.isEmpty() && usuarios.countByPapel(Papel.MODERADOR) == 0;
        if (listado || primeiro) u.setPapel(Papel.MODERADOR);
    }

    static String normalizar(String email) {
        String e = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (e.length() > 254 || !EMAIL.matcher(e).matches()) throw new IllegalArgumentException("Digite um e-mail válido.");
        return e;
    }

    private static boolean temTexto(String s) {
        return s != null && !s.isBlank();
    }

    private static String limitar(String s, int max) {
        String t = s.trim().replaceAll("\\s+", " ");
        return t.length() > max ? t.substring(0, max) : t;
    }
}
