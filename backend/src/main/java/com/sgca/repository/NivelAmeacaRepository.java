package com.sgca.repository;

import com.sgca.model.entity.NivelAmeaca;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NivelAmeacaRepository extends JpaRepository<NivelAmeaca, UUID> {

    List<NivelAmeaca> findByVersaoMetodologiaIdOrderByOrdem(UUID versaoMetodologiaId);
}
