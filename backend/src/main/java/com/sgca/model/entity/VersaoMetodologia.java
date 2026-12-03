package com.sgca.model.entity;

import com.sgca.model.enums.StatusMetodologia;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Versão da metodologia. Gerida apenas por migrations; somente leitura na aplicação. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
public class VersaoMetodologia {

    @Id
    private UUID id;

    private UUID metodologiaId;
    private String versao;

    @Enumerated(EnumType.STRING)
    private StatusMetodologia status;

    private String referenciaEspecificacao;
    private OffsetDateTime criadoEm;
}
