package com.sgca.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Ameaça registrada por um operador. As classificações ficam nas avaliações. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ameaca {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID proprietarioId;
    private String titulo;
    private String descricao;
    private String sistemaReferencia;

    @ManyToMany
    @JoinTable(
            name = "ameaca_dominio",
            joinColumns = @JoinColumn(name = "ameaca_id"),
            inverseJoinColumns = @JoinColumn(name = "dominio_id"))
    private Set<Dominio> dominios = new HashSet<>();

    private OffsetDateTime criadoEm;

    private OffsetDateTime atualizadoEm;

    private OffsetDateTime arquivadoEm;

    public Ameaca(
            UUID proprietarioId,
            String titulo,
            String descricao,
            String sistemaReferencia,
            Collection<Dominio> dominios) {
        this.proprietarioId = proprietarioId;
        this.titulo = titulo;
        this.descricao = descricao;
        this.sistemaReferencia = sistemaReferencia;
        this.dominios.addAll(dominios);
        this.criadoEm = agora();
        this.atualizadoEm = this.criadoEm;
    }

    /** Substitui a identificação (título, descrição, sistema de referência e domínios). */
    public void editar(String titulo, String descricao, String sistemaReferencia, Collection<Dominio> dominios) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.sistemaReferencia = sistemaReferencia;
        this.dominios.clear();
        this.dominios.addAll(dominios);
        this.atualizadoEm = agora();
    }

    /** Tira a ameaça da central sem apagar o histórico. Idempotente. */
    public void arquivar() {
        if (arquivadoEm == null) {
            arquivadoEm = agora();
            atualizadoEm = arquivadoEm;
        }
    }

    /** Devolve a ameaça arquivada à central. Idempotente. */
    public void restaurar() {
        if (arquivadoEm != null) {
            arquivadoEm = null;
            atualizadoEm = agora();
        }
    }

    public boolean isArquivada() {
        return arquivadoEm != null;
    }

    /** Precisão de microssegundos, a mesma do PostgreSQL. */
    private static OffsetDateTime agora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
