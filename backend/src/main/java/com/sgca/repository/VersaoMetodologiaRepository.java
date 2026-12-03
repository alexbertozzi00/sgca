package com.sgca.repository;

import com.sgca.model.entity.VersaoMetodologia;
import com.sgca.model.enums.StatusMetodologia;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VersaoMetodologiaRepository extends JpaRepository<VersaoMetodologia, UUID> {

    List<VersaoMetodologia> findByStatus(StatusMetodologia status);

    Optional<VersaoMetodologia> findByMetodologiaIdAndStatus(UUID metodologiaId, StatusMetodologia status);

    Optional<VersaoMetodologia> findByMetodologiaIdAndVersao(UUID metodologiaId, String versao);
}
