package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findTop50ByUsuarioIdOrderByEnviadaEmDesc(Long usuarioId);

    long countByUsuarioIdAndLidaFalse(Long usuarioId);

    long countByRelatoIdAndEnviadaEmAfter(Long relatoId, Instant desde);

    long countByUsuarioIdAndConversaIdAndEnviadaEmAfter(Long usuarioId, Long conversaId, Instant desde);

    @Modifying
    @Query("update Notificacao n set n.lida = true where n.usuarioId = :usuarioId and n.lida = false")
    int marcarLidas(@Param("usuarioId") Long usuarioId);

    @Modifying
    @Query("update Notificacao n set n.usuarioId = :usuarioId where n.usuarioId is null and n.contatoHash = :contatoHash")
    int assumirAntigas(@Param("usuarioId") Long usuarioId, @Param("contatoHash") String contatoHash);
}
