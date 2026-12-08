package com.sgca.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Token de acesso pessoal de um operador. Guarda só o hash; o token em claro nunca é persistido. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TokenAcesso {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID usuarioId;
    private String nome;

    /** Início do token em claro, só para o operador reconhecê-lo na listagem. */
    private String prefixo;

    private String hash;
    private OffsetDateTime criadoEm;
    private OffsetDateTime ultimoUsoEm;

    public TokenAcesso(UUID usuarioId, String nome, String prefixo, String hash) {
        this.usuarioId = usuarioId;
        this.nome = nome;
        this.prefixo = prefixo;
        this.hash = hash;
        this.criadoEm = agora();
    }

    public void registrarUso() {
        this.ultimoUsoEm = agora();
    }

    /** Precisão de microssegundos, a mesma do PostgreSQL. */
    private static OffsetDateTime agora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
