package com.sgca.model.entity;

import com.sgca.model.enums.CategoriaOpcao;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Item de vocabulário controlado (contenção, comportamento, estado da ameaça, natureza, probabilidade). */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
public class OpcaoMetodologia {

    @Id
    private UUID id;

    private UUID versaoMetodologiaId;

    @Enumerated(EnumType.STRING)
    private CategoriaOpcao categoria;

    private String codigo;
    private String nome;
    private short ordemExibicao;
}
