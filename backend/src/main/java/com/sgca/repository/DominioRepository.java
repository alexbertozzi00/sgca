package com.sgca.repository;

import com.sgca.model.entity.Dominio;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DominioRepository extends JpaRepository<Dominio, UUID> {

    List<Dominio> findByAtivoTrueOrderByOrdemExibicao();
}
