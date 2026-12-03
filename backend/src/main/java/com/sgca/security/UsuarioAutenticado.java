package com.sgca.security;

import com.sgca.model.entity.Usuario;
import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Usuário autenticado na sessão. O {@link #getId()} é a única fonte confiável de propriedade de
 * recursos: nunca usar IDs de usuário enviados pelo cliente.
 */
public final class UsuarioAutenticado implements UserDetails, CredentialsContainer, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final List<GrantedAuthority> PERFIS = List.of(new SimpleGrantedAuthority("ROLE_OPERATOR"));

    private final UUID id;
    private final String login;
    private final String nomeExibicao;
    private final boolean ativo;
    private String senhaHash;

    UsuarioAutenticado(Usuario usuario) {
        this.id = usuario.getId();
        this.login = usuario.getLogin();
        this.nomeExibicao = usuario.getNomeExibicao();
        this.ativo = usuario.isAtivo();
        this.senhaHash = usuario.getSenhaHash();
    }

    public UUID getId() {
        return id;
    }

    public String getNomeExibicao() {
        return nomeExibicao;
    }

    @Override
    public String getUsername() {
        return login;
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return PERFIS;
    }

    @Override
    public void eraseCredentials() {
        this.senhaHash = null;
    }
}
