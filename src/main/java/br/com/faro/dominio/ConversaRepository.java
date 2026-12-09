package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversaRepository extends JpaRepository<Conversa, Long> {
    Optional<Conversa> findByMatchId(Long matchId);

    @Query("""
            select c from Conversa c
            where c.tutorId = :usuarioId or c.localizadorId = :usuarioId
            order by c.atualizadaEm desc
            """)
    List<Conversa> doUsuario(@Param("usuarioId") Long usuarioId);
}
