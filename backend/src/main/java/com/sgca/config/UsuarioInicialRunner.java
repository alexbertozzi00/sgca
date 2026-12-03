package com.sgca.config;

import com.sgca.model.entity.Usuario;
import com.sgca.repository.UsuarioRepository;
import com.sgca.utils.LoginUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria na inicialização o usuário configurado em {@code sgca.bootstrap.*}, caso ainda não exista.
 * Não há cadastro público de usuários; a senha de um usuário existente nunca é sobrescrita.
 */
@Component
public class UsuarioInicialRunner implements ApplicationRunner {

    public static final int TAMANHO_MINIMO_SENHA = 12;

    private static final Logger log = LoggerFactory.getLogger(UsuarioInicialRunner.class);

    private final UsuarioInicialProperties properties;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioInicialRunner(
            UsuarioInicialProperties properties, UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isConfigurado()) {
            return;
        }
        String login = LoginUtils.normalizar(properties.login());
        if (!LoginUtils.isValido(login)) {
            throw new IllegalStateException(
                    "sgca.bootstrap.username inválido: use 3 a 64 caracteres entre a-z, 0-9, '.', '_' e '-'.");
        }
        if (usuarioRepository.existsByLogin(login)) {
            log.info("Usuário inicial '{}' já existe; nenhuma alteração realizada.", login);
            return;
        }
        String senha = properties.senha();
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalStateException(
                    "sgca.bootstrap.password deve ter ao menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        String nomeExibicao =
                properties.nomeExibicao() == null || properties.nomeExibicao().isBlank()
                        ? null
                        : properties.nomeExibicao().strip();
        usuarioRepository.save(new Usuario(login, passwordEncoder.encode(senha), nomeExibicao));
        log.info("Usuário inicial '{}' criado.", login);
    }
}
