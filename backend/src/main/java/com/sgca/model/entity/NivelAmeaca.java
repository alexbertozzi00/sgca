package com.sgca.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Classe da escala de ameaças (Rato … Deus) de uma versão da metodologia. */
@Entity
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

    protected NivelAmeaca() {}

    public UUID getId() {
        return id;
    }

    public UUID getVersaoMetodologiaId() {
        return versaoMetodologiaId;
    }

    public String getCodigo() {
        return codigo;
    }

    public int getOrdem() {
        return ordem;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCor() {
        return cor;
    }
}
