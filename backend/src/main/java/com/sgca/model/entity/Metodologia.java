package com.sgca.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Metodologia de classificação. O sistema pode ter várias; gerida apenas por migrations. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Table(name = "methodology")
public class Metodologia {

    @Id
    private UUID id;

    @Column(name = "code", nullable = false, length = 40)
    private String codigo;

    @Column(name = "name", nullable = false, length = 120)
    private String nome;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String descricao;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime criadoEm;
}
