package com.sgca.repository;

import com.sgca.model.entity.Ameaca;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Toda consulta filtra pelo proprietário: ameaça de outro operador é tratada como inexistente. */
public interface AmeacaRepository extends JpaRepository<Ameaca, UUID> {

    Optional<Ameaca> findByIdAndProprietarioId(UUID id, UUID proprietarioId);

    List<Ameaca> findByProprietarioIdAndArquivadoEmIsNullOrderByCriadoEmDesc(UUID proprietarioId);

    List<Ameaca> findByProprietarioIdAndArquivadoEmIsNotNullOrderByArquivadoEmDesc(UUID proprietarioId);
}
