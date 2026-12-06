package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MensagemRepository extends JpaRepository<Mensagem, Long> {
    List<Mensagem> findByConversaIdOrderByEnviadaEmAsc(Long conversaId);

    Optional<Mensagem> findFirstByConversaIdOrderByEnviadaEmDesc(Long conversaId);

    long countByConversaIdAndAutorIdNotAndLidaFalse(Long conversaId, Long autorId);

    @Modifying
    @Query("update Mensagem m set m.lida = true where m.conversaId = :conversaId and m.autorId <> :leitorId and m.lida = false")
    int marcarLidas(@Param("conversaId") Long conversaId, @Param("leitorId") Long leitorId);
}
