package com.sgca.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Domínio afetado por uma ameaça (catálogo global). */
@Entity
@Immutable
@Table(name = "domain")
public class Dominio {

    @Id
    private UUID id;

    @Column(name = "code", nullable = false, length = 40)
    private String codigo;

    @Column(name = "name", nullable = false, length = 60)
    private String nome;

    @Column(name = "display_order", nullable = false)
    private short ordemExibicao;

    @Column(name = "active", nullable = false)
    private boolean ativo;

    protected Dominio() {}

    public UUID getId() {
        return id;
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

    public boolean isAtivo() {
        return ativo;
    }
}
