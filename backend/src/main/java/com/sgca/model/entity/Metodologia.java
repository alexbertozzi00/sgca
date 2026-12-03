package com.sgca.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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
public class Metodologia {

    @Id
    private UUID id;

    private String codigo;
    private String nome;
    private String descricao;
    private OffsetDateTime criadoEm;
}
