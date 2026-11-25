package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    List<Notificacao> findByContatoOrderByEnviadaEmDesc(String contato);

    long countByRelatoIdAndEnviadaEmAfter(Long relatoId, Instant desde);
}
