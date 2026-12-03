package com.sgca.repository;

import com.sgca.model.entity.Atributo;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AtributoRepository extends JpaRepository<Atributo, UUID> {

    List<Atributo> findByVersaoMetodologiaIdOrderByOrdemExibicao(UUID versaoMetodologiaId);
}
