package com.sgca.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sgca.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

class UsuarioInicialRunnerTest {

    final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);

    UsuarioInicialRunner runner(String login, String senha) {
        return new UsuarioInicialRunner(
                new UsuarioInicialProperties(login, senha, ""),
                usuarioRepository,
                PasswordEncoderFactories.createDelegatingPasswordEncoder());
    }

    @Test
    void naoFazNadaSemConfiguracao() {
        runner("", "").run(new DefaultApplicationArguments());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rejeitaSenhaCurta() {
        assertThatThrownBy(() -> runner("admin", "curta").run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("12");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rejeitaLoginInvalido() {
        assertThatThrownBy(() -> runner("a b", "senha-suficientemente-longa").run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void nuncaSobrescreveUsuarioExistente() {
        when(usuarioRepository.existsByLogin("admin")).thenReturn(true);
        runner("Admin", "qualquer").run(new DefaultApplicationArguments());
        verify(usuarioRepository, never()).save(any());
    }
}
