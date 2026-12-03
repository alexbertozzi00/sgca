package com.sgca.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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
public class Atributo {

    @Id
    private UUID id;

    private UUID versaoMetodologiaId;
    private String codigo;
    private String nome;
    private String descricao;
    private short ordemExibicao;
    private short notaMinima;
    private short notaMaxima;
}
