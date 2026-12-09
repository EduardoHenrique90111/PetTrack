package br.com.faro.web;

import br.com.faro.dominio.Usuario;
import br.com.faro.seguranca.LimitePorIp;
import br.com.faro.seguranca.Logado;
import br.com.faro.seguranca.UsuarioLogadoResolver;
import br.com.faro.servico.AutenticacaoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AutenticacaoService auth;
    private final LimitePorIp limite;

    /** Senhas erradas por rede: freia quem tenta adivinhar senhas de várias contas. Acertos não contam. */
    private final LimitePorIp limiteSenha = new LimitePorIp(30, Duration.ofMinutes(15),
            "Muitas tentativas de entrar a partir desta rede. Espere alguns minutos.");

    public AuthController(AutenticacaoService auth, LimitePorIp limite) {
        this.auth = auth;
        this.limite = limite;
    }

    /** proposito: "cadastro", "senha" (esqueci minha senha) ou vazio (entrar só com o código). */
    public record PedidoCodigo(String email, String nome, String bairro, String proposito) {}

    /** senha: opcional; quando vem, cria ou troca a senha da conta junto com a confirmação do código. */
    public record Verificacao(String email, String codigo, String senha) {}

    public record Login(String email, String senha) {}

    public record SessaoAberta(UsuarioDto usuario, boolean novo, String token, Instant expiraEm) {}

    public record EstadoSessao(UsuarioDto usuario, boolean emailConfigurado) {}

    @GetMapping("/sessao")
    public EstadoSessao sessao(@Logado(obrigatorio = false) Usuario u) {
        return new EstadoSessao(u == null ? null : UsuarioDto.de(u), auth.emailConfigurado());
    }

    @PostMapping("/codigo")
    public AutenticacaoService.Pedido codigo(@RequestBody PedidoCodigo corpo, HttpServletRequest req) {
        if (corpo == null) throw new IllegalArgumentException("Digite um e-mail válido.");
        limite.registrar(req.getRemoteAddr());
        return auth.solicitarCodigo(corpo.email(), corpo.nome(), corpo.bairro(), corpo.proposito());
    }

    @PostMapping("/entrar")
    public SessaoAberta entrar(@RequestBody Login corpo, HttpServletRequest req, HttpServletResponse resp) {
        if (corpo == null) throw new IllegalArgumentException("Informe o e-mail e a senha.");
        limiteSenha.conferir(req.getRemoteAddr());
        AutenticacaoService.Acesso acesso;
        try {
            acesso = auth.entrar(corpo.email(), corpo.senha());
        } catch (IllegalArgumentException e) {
            limiteSenha.registrar(req.getRemoteAddr());
            throw e;
        }
        return abrir(acesso, req, resp);
    }

    @PostMapping("/verificar")
    public SessaoAberta verificar(@RequestBody Verificacao corpo, HttpServletRequest req, HttpServletResponse resp) {
        if (corpo == null) throw new IllegalArgumentException("Informe o e-mail e o código.");
        return abrir(auth.verificar(corpo.email(), corpo.codigo(), corpo.senha()), req, resp);
    }

    private SessaoAberta abrir(AutenticacaoService.Acesso a, HttpServletRequest req, HttpServletResponse resp) {
        long segundos = Duration.between(Instant.now(), a.expiraEm()).getSeconds();
        resp.addHeader(HttpHeaders.SET_COOKIE, cookie(a.token(), segundos, req.isSecure()).toString());
        return new SessaoAberta(UsuarioDto.de(a.usuario()), a.novo(), a.token(), a.expiraEm());
    }

    @GetMapping("/eu")
    public UsuarioDto eu(@Logado Usuario u) {
        return UsuarioDto.de(u);
    }

    @PostMapping("/sair")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sair(HttpServletRequest req, HttpServletResponse resp) {
        auth.sair(UsuarioLogadoResolver.token(req));
        resp.addHeader(HttpHeaders.SET_COOKIE, cookie("", 0, req.isSecure()).toString());
    }

    private static ResponseCookie cookie(String valor, long segundos, boolean seguro) {
        return ResponseCookie.from(UsuarioLogadoResolver.COOKIE, valor)
                .httpOnly(true).secure(seguro).sameSite("Lax").path("/").maxAge(segundos).build();
    }
}
