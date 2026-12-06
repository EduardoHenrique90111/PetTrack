package br.com.faro.web;

import br.com.faro.dominio.Usuario;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.AutenticacaoService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final AutenticacaoService auth;

    public UsuarioController(AutenticacaoService auth) {
        this.auth = auth;
    }

    public record Perfil(String nome, String bairro, String tema) {}

    @PutMapping("/eu")
    public UsuarioDto atualizar(@Logado Usuario u, @RequestBody Perfil corpo) {
        if (corpo == null) throw new IllegalArgumentException("Nada para atualizar.");
        return UsuarioDto.de(auth.atualizarPerfil(u.getId(), corpo.nome(), corpo.bairro(), corpo.tema()));
    }
}
