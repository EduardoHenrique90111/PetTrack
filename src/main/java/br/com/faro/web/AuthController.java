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

    public AuthController(AutenticacaoService auth, LimitePorIp limite) {
        this.auth = auth;
        this.limite = limite;
    }

    public record PedidoCodigo(String email, String nome, String bairro) {}

    public record Verificacao(String email, String codigo) {}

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
        return auth.solicitarCodigo(corpo.email(), corpo.nome(), corpo.bairro());
    }

    @PostMapping("/verificar")
    public SessaoAberta verificar(@RequestBody Verificacao corpo, HttpServletRequest req, HttpServletResponse resp) {
        if (corpo == null) throw new IllegalArgumentException("Informe o e-mail e o código.");
        AutenticacaoService.Acesso a = auth.verificar(corpo.email(), corpo.codigo());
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
