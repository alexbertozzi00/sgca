package com.sgca.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Operador da aplicação. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String login;
    private String senhaHash;
    private String nomeExibicao;
    private boolean ativo = true;

    @Column(insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    public Usuario(String login, String senhaHash, String nomeExibicao) {
        this.login = login;
        this.senhaHash = senhaHash;
        this.nomeExibicao = nomeExibicao;
    }
}
