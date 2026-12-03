package com.sgca.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Dimensão do perfil de uma ameaça (Impacto, Abrangência…) com sua faixa de notas. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Table(name = "attribute_definition")
public class Atributo {

    @Id
    private UUID id;

    @Column(name = "methodology_version_id", nullable = false)
    private UUID versaoMetodologiaId;

    @Column(name = "code", nullable = false, length = 40)
    private String codigo;

    @Column(name = "name", nullable = false, length = 60)
    private String nome;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String descricao;

    @Column(name = "display_order", nullable = false)
    private short ordemExibicao;

    @Column(name = "min_score", nullable = false)
    private short notaMinima;

    @Column(name = "max_score", nullable = false)
    private short notaMaxima;
}
