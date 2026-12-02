package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface RelatoRepository extends JpaRepository<Relato, Long> {
    @Query("""
            select r from Relato r
            where r.tipo = :tipo and r.status = br.com.faro.dominio.StatusRelato.ATIVO
              and r.latitude between :latMin and :latMax
              and r.longitude between :lonMin and :lonMax
            """)
    List<Relato> buscarAtivosNaCaixa(@Param("tipo") TipoRelato tipo,
                                     @Param("latMin") double latMin, @Param("latMax") double latMax,
                                     @Param("lonMin") double lonMin, @Param("lonMax") double lonMax);

    List<Relato> findTop50ByStatusOrderByCriadoEmDesc(StatusRelato status);

    List<Relato> findTop50ByTipoAndStatusOrderByCriadoEmDesc(TipoRelato tipo, StatusRelato status);

    long countByStatus(StatusRelato status);

    long countByTipoAndStatus(TipoRelato tipo, StatusRelato status);

    long countByCriadoEmAfter(Instant desde);
}
