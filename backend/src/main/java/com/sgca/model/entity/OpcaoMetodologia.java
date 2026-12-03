package com.sgca.model.entity;

import com.sgca.model.enums.CategoriaOpcao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Item de vocabulário controlado (contenção, comportamento, estado da ameaça). */
@Entity
@Immutable
@Table(name = "methodology_option")
public class OpcaoMetodologia {

    @Id
    private UUID id;

    @Column(name = "methodology_version_id", nullable = false)
    private UUID versaoMetodologiaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private CategoriaOpcao categoria;

    @Column(name = "code", nullable = false, length = 40)
    private String codigo;

    @Column(name = "name", nullable = false, length = 60)
    private String nome;

    @Column(name = "display_order", nullable = false)
    private short ordemExibicao;

    protected OpcaoMetodologia() {}

    public UUID getId() {
        return id;
    }

    public UUID getVersaoMetodologiaId() {
        return versaoMetodologiaId;
    }

    public CategoriaOpcao getCategoria() {
        return categoria;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public int getOrdemExibicao() {
        return ordemExibicao;
    }
}
