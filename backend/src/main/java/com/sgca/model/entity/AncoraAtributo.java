package com.sgca.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Significado de uma nota-âncora de um atributo (0, 3, 5, 7, 10); notas intermediárias são interpoladas. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
public class AncoraAtributo {

    @Id
    private UUID id;

    private UUID atributoId;
    private short nota;
    private String descricao;

    /** {@code null} = âncora sem exemplo. */
    private String exemplo;
}
