package br.com.faro.seguranca;

import br.com.faro.dominio.Usuario;
import br.com.faro.servico.AutenticacaoService;
import br.com.faro.servico.NaoAutenticado;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@Component
public class UsuarioLogadoResolver implements HandlerMethodArgumentResolver {
    public static final String COOKIE = "pt_sessao";

    private final AutenticacaoService auth;

    public UsuarioLogadoResolver(AutenticacaoService auth) {
        this.auth = auth;
    }

    @Override
    public boolean supportsParameter(MethodParameter p) {
        return p.hasParameterAnnotation(Logado.class) && Usuario.class.equals(p.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter p, ModelAndViewContainer mav, NativeWebRequest req, WebDataBinderFactory f) {
        HttpServletRequest http = req.getNativeRequest(HttpServletRequest.class);
        Usuario u = http == null ? null : auth.usuarioDoToken(token(http)).orElse(null);
        Logado anotacao = p.getParameterAnnotation(Logado.class);
        if (u == null && anotacao != null && anotacao.obrigatorio()) {
            throw new NaoAutenticado("Entre na sua conta para continuar.");
        }
        return u;
    }

    public static String token(HttpServletRequest http) {
        String cabecalho = http.getHeader("Authorization");
        if (cabecalho != null && cabecalho.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return cabecalho.substring(7).trim();
        }
        if (http.getCookies() != null) {
            for (Cookie c : http.getCookies()) {
                if (COOKIE.equals(c.getName())) return c.getValue();
            }
        }
        return null;
    }
}
