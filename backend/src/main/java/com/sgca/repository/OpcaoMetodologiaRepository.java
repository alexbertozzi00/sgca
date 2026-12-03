package com.sgca.repository;

import com.sgca.model.entity.OpcaoMetodologia;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OpcaoMetodologiaRepository extends JpaRepository<OpcaoMetodologia, UUID> {

    List<OpcaoMetodologia> findByVersaoMetodologiaIdOrderByCategoriaAscOrdemExibicaoAsc(UUID versaoMetodologiaId);
}
