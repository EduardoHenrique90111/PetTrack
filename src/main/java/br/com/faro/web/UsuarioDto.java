package br.com.faro.web;

import br.com.faro.dominio.Usuario;

public record UsuarioDto(Long id, String email, String nome, String nomePublico, String bairro, String tema,
                         boolean moderador, boolean perfilCompleto, String fotoUrl, boolean temSenha) {
    public static UsuarioDto de(Usuario u) {
        return new UsuarioDto(u.getId(), u.getEmail(), u.nomeOuEmail(), u.nomePublico(), u.getBairro(), u.getTema(),
                u.isModerador(), u.getNome() != null && !u.getNome().isBlank(), u.fotoUrl(), u.temSenha());
    }
}
