package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface CodigoAcessoRepository extends JpaRepository<CodigoAcesso, Long> {
    Optional<CodigoAcesso> findFirstByUsuarioIdAndUsadoFalseOrderByCriadoEmDesc(Long usuarioId);

    Optional<CodigoAcesso> findFirstByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);

    long countByUsuarioIdAndCriadoEmAfter(Long usuarioId, Instant desde);

    @Modifying
    @Query("update CodigoAcesso c set c.usado = true where c.usuarioId = :usuarioId and c.usado = false")
    int invalidarAbertos(@Param("usuarioId") Long usuarioId);
}
