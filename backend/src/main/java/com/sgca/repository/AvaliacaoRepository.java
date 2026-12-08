package com.sgca.repository;

import com.sgca.model.dto.OrigemUltimaAvaliacaoDto;
import com.sgca.model.entity.Avaliacao;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, UUID> {

    /** Avaliação atual: a mais recente, com desempate determinístico pelo id. */
    Optional<Avaliacao> findFirstByAmeacaIdOrderByCriadoEmDescIdDesc(UUID ameacaId);

    /** Origem da avaliação atual de cada ameaça, numa só consulta (mesma ordenação, pelo índice de avaliação atual). */
    @Query(nativeQuery = true, value = """
            select distinct on (ameaca_id) ameaca_id as "ameacaId", origem
            from avaliacao
            where ameaca_id in (:ameacaIds)
            order by ameaca_id, criado_em desc, id desc""")
    List<OrigemUltimaAvaliacaoDto> buscarOrigensAtuais(Collection<UUID> ameacaIds);
}
