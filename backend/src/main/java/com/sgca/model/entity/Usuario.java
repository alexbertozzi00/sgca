package com.sgca.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Operador da aplicação. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "app_user")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "username", nullable = false, unique = true, length = 64)
    private String login;

    @Column(name = "password_hash", nullable = false)
    private String senhaHash;

    @Column(name = "display_name", length = 120)
    private String nomeExibicao;

    @Column(name = "enabled", nullable = false)
    private boolean ativo = true;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    public Usuario(String login, String senhaHash, String nomeExibicao) {
        this.login = login;
        this.senhaHash = senhaHash;
        this.nomeExibicao = nomeExibicao;
    }
}
