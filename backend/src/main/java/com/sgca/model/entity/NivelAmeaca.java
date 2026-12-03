package com.sgca.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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
public class NivelAmeaca {

    @Id
    private UUID id;

    private UUID versaoMetodologiaId;
    private String codigo;
    private short ordem;
    private String nome;
    private String descricao;
    private String cor;
}
