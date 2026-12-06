package br.com.faro.dominio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnimalRepository extends JpaRepository<Animal, Long> {
    List<Animal> findByTutorIdOrderByCriadoEmDesc(Long tutorId);

    long countByTutorId(Long tutorId);
}
