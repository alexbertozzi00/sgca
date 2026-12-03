package com.sgca.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Domínio afetado por uma ameaça (catálogo global). */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
public class Dominio {

    @Id
    private UUID id;

    private String codigo;
    private String nome;
    private short ordemExibicao;
    private boolean ativo;
}
