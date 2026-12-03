package com.sgca.repository;

import com.sgca.model.entity.VersaoMetodologia;
import com.sgca.model.enums.StatusMetodologia;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VersaoMetodologiaRepository extends JpaRepository<VersaoMetodologia, UUID> {

    Optional<VersaoMetodologia> findByStatus(StatusMetodologia status);

    Optional<VersaoMetodologia> findByVersao(String versao);
}
