package com.sgca.model.entity;

import com.sgca.model.enums.StatusMetodologia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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
@Table(name = "methodology_version")
public class VersaoMetodologia {

    @Id
    private UUID id;

    @Column(name = "methodology_id", nullable = false)
    private UUID metodologiaId;

    @Column(name = "version", nullable = false, length = 20)
    private String versao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusMetodologia status;

    @Column(name = "specification_ref", nullable = false)
    private String referenciaEspecificacao;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime criadoEm;
}
