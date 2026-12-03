package com.sgca.repository;

import com.sgca.model.entity.Metodologia;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MetodologiaRepository extends JpaRepository<Metodologia, UUID> {

    Optional<Metodologia> findByCodigo(String codigo);

    List<Metodologia> findAllByOrderByNome();
}
