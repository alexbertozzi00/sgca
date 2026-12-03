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

/** Classe da escala de ameaças (Rato … Deus) de uma versão da metodologia. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Table(name = "threat_level")
public class NivelAmeaca {

    @Id
    private UUID id;

    @Column(name = "methodology_version_id", nullable = false)
    private UUID versaoMetodologiaId;

    @Column(name = "code", nullable = false, length = 40)
    private String codigo;

    @Column(name = "ordinal", nullable = false)
    private short ordem;

    @Column(name = "name", nullable = false, length = 60)
    private String nome;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String descricao;

    @Column(name = "color", nullable = false, length = 7)
    private String cor;
}
