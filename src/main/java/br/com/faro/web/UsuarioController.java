package br.com.faro.web;

import br.com.faro.dominio.Usuario;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.AutenticacaoService;
import br.com.faro.servico.FotoPerfilService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final AutenticacaoService auth;
    private final FotoPerfilService fotos;

    public UsuarioController(AutenticacaoService auth, FotoPerfilService fotos) {
        this.auth = auth;
        this.fotos = fotos;
    }

    public record Perfil(String nome, String bairro, String tema) {}

    public record TrocaSenha(String senhaAtual, String novaSenha) {}

    @PutMapping("/eu")
    public UsuarioDto atualizar(@Logado Usuario u, @RequestBody Perfil corpo) {
        if (corpo == null) throw new IllegalArgumentException("Nada para atualizar.");
        return UsuarioDto.de(auth.atualizarPerfil(u.getId(), corpo.nome(), corpo.bairro(), corpo.tema()));
    }

    @PutMapping("/eu/senha")
    public UsuarioDto senha(@Logado Usuario u, @RequestBody TrocaSenha corpo) {
        if (corpo == null) throw new IllegalArgumentException("Informe a nova senha.");
        return UsuarioDto.de(auth.definirSenha(u.getId(), corpo.senhaAtual(), corpo.novaSenha()));
    }

    @PostMapping("/eu/foto")
    public UsuarioDto trocarFoto(@Logado Usuario u, @RequestParam("foto") MultipartFile foto) throws IOException {
        return UsuarioDto.de(fotos.trocar(u.getId(), foto.getBytes()));
    }

    @DeleteMapping("/eu/foto")
    public UsuarioDto removerFoto(@Logado Usuario u) {
        return UsuarioDto.de(fotos.remover(u.getId()));
    }

    /** Fotos de perfil só aparecem para quem está logado (ranking, conversas). */
    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> foto(@Logado Usuario quemVe, @PathVariable Long id) throws IOException {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .body(fotos.ler(id));
    }
}
