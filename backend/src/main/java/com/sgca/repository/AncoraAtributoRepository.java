package com.sgca.repository;

import com.sgca.model.entity.AncoraAtributo;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AncoraAtributoRepository extends JpaRepository<AncoraAtributo, UUID> {

    List<AncoraAtributo> findByAtributoIdInOrderByNota(Collection<UUID> atributoIds);
}
