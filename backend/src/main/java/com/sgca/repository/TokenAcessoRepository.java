package com.sgca.repository;

import com.sgca.model.entity.TokenAcesso;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenAcessoRepository extends JpaRepository<TokenAcesso, UUID> {

    Optional<TokenAcesso> findByHash(String hash);

    Optional<TokenAcesso> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    List<TokenAcesso> findByUsuarioIdOrderByCriadoEmDesc(UUID usuarioId);
}
