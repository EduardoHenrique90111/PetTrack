package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByPerdidoIdAndEncontradoId(Long perdidoId, Long encontradoId);

    @Query("""
            select m from Match m
            where (m.perdido.id = :relatoId or m.encontrado.id = :relatoId)
              and m.status <> br.com.faro.dominio.StatusMatch.DESCARTADO
            order by m.score desc
            """)
    List<Match> buscarPorRelato(@Param("relatoId") Long relatoId);
}
