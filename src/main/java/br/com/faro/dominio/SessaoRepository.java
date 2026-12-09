package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface SessaoRepository extends JpaRepository<Sessao, Long> {
    Optional<Sessao> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from Sessao s where s.tokenHash = :tokenHash")
    int apagarPorToken(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("delete from Sessao s where s.usuarioId = :usuarioId")
    int apagarDoUsuario(@Param("usuarioId") Long usuarioId);

    @Modifying
    @Query("delete from Sessao s where s.expiraEm < :agora")
    int apagarVencidas(@Param("agora") Instant agora);
}
