package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DenunciaRepository extends JpaRepository<Denuncia, Long> {
    boolean existsByRelatoIdAndAutorId(Long relatoId, Long autorId);

    List<Denuncia> findByStatusOrderByCriadaEmAsc(StatusDenuncia status);

    List<Denuncia> findByRelatoIdAndStatus(Long relatoId, StatusDenuncia status);

    long countByStatus(StatusDenuncia status);
}
