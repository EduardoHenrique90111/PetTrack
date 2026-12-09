package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {
    List<Atividade> findByUsuarioIdOrderByCriadaEmDesc(Long usuarioId);

    boolean existsByUsuarioIdAndTipoAndReferenciaId(Long usuarioId, TipoAtividade tipo, Long referenciaId);

    long countByUsuarioIdAndTipoAndCriadaEmAfter(Long usuarioId, TipoAtividade tipo, Instant desde);

    @Query("select coalesce(sum(a.pontos), 0) from Atividade a where a.usuarioId = :usuarioId")
    long somarPontos(@Param("usuarioId") Long usuarioId);

    @Query("""
            select a.usuarioId, sum(a.pontos) from Atividade a
            where a.usuarioId in :ids
            group by a.usuarioId
            """)
    List<Object[]> somarPontosDe(@Param("ids") Collection<Long> ids);

    @Query("""
            select a.usuarioId, sum(a.pontos) from Atividade a
            where a.criadaEm >= :desde
            group by a.usuarioId
            order by sum(a.pontos) desc
            """)
    List<Object[]> rankingGeral(@Param("desde") Instant desde);

    @Query("""
            select a.usuarioId, sum(a.pontos) from Atividade a, Usuario u
            where u.id = a.usuarioId and a.criadaEm >= :desde and lower(u.bairro) = :bairro
            group by a.usuarioId
            order by sum(a.pontos) desc
            """)
    List<Object[]> rankingDoBairro(@Param("desde") Instant desde, @Param("bairro") String bairro);
}
