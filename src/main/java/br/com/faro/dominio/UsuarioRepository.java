package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailHash(String emailHash);

    long countByPapel(Papel papel);

    long countByUltimoAcessoAfter(Instant desde);
}
