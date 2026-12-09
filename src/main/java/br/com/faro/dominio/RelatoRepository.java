package br.com.faro.dominio;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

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

    @Query("""
            select r from Relato r
            where r.status = br.com.faro.dominio.StatusRelato.ATIVO
              and r.latitude between :latMin and :latMax
              and r.longitude between :lonMin and :lonMax
            order by r.criadoEm desc
            """)
    List<Relato> buscarAtivosNaArea(@Param("latMin") double latMin, @Param("latMax") double latMax,
                                    @Param("lonMin") double lonMin, @Param("lonMax") double lonMax,
                                    Pageable pagina);

    List<Relato> findTop50ByStatusOrderByCriadoEmDesc(StatusRelato status);

    List<Relato> findTop50ByTipoAndStatusOrderByCriadoEmDesc(TipoRelato tipo, StatusRelato status);

    List<Relato> findByStatusOrderByCriadoEmDesc(StatusRelato status, Pageable pagina);

    List<Relato> findByOrderByCriadoEmDesc(Pageable pagina);

    List<Relato> findTop50ByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);

    Optional<Relato> findFirstByAnimalIdAndTipoAndStatusOrderByCriadoEmDesc(Long animalId, TipoRelato tipo, StatusRelato status);

    long countByStatus(StatusRelato status);

    long countByTipoAndStatus(TipoRelato tipo, StatusRelato status);

    long countByCriadoEmAfter(Instant desde);

    long countByUsuarioIdAndCriadoEmAfter(Long usuarioId, Instant desde);

    @Modifying
    @Query("update Relato r set r.usuarioId = :usuarioId where r.usuarioId is null and r.contatoHash = :contatoHash")
    int assumirAntigos(@Param("usuarioId") Long usuarioId, @Param("contatoHash") String contatoHash);

    @Modifying
    @Query("update Relato r set r.animalId = null where r.animalId = :animalId")
    int desvincularAnimal(@Param("animalId") Long animalId);
}
