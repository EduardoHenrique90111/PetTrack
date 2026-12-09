package br.com.faro.servico;

import br.com.faro.dominio.Usuario;
import br.com.faro.dominio.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.NoSuchElementException;

/** Foto de perfil das contas: guardada no banco, quadrada, sem metadados (GPS, aparelho). */
@Service
public class FotoPerfilService {
    static final int LADO = 320;

    private final UsuarioRepository usuarios;
    private final ArmazenamentoFotos fotos;

    public FotoPerfilService(UsuarioRepository usuarios, ArmazenamentoFotos fotos) {
        this.usuarios = usuarios;
        this.fotos = fotos;
    }

    @Transactional
    public Usuario trocar(Long usuarioId, byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) throw new IllegalArgumentException("Escolha uma foto.");
        Usuario u = conta(usuarioId);
        String antiga = u.getFoto();
        u.setFoto(fotos.salvarAvatar(bytes, LADO));
        fotos.apagar(antiga);
        return u;
    }

    @Transactional
    public Usuario remover(Long usuarioId) {
        Usuario u = conta(usuarioId);
        fotos.apagar(u.getFoto());
        u.setFoto(null);
        return u;
    }

    @Transactional(readOnly = true)
    public byte[] ler(Long usuarioId) throws IOException {
        Usuario u = conta(usuarioId);
        if (u.getFoto() == null) throw new NoSuchElementException("Esta conta não tem foto de perfil.");
        return fotos.ler(u.getFoto());
    }

    private Usuario conta(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new NoSuchElementException("Conta não encontrada."));
    }
}
