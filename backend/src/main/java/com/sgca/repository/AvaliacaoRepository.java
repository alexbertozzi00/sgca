package com.sgca.repository;

import com.sgca.model.entity.Avaliacao;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, UUID> {

    /** Avaliação atual: a mais recente, com desempate determinístico pelo id. */
    Optional<Avaliacao> findFirstByAmeacaIdOrderByCriadoEmDescIdDesc(UUID ameacaId);
}
