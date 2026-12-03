package com.sgca;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/**
 * Contexto compartilhado dos testes de integração (um único container PostgreSQL por execução).
 * O usuário de bootstrap é criado pela própria aplicação, exercitando o {@code UsuarioInicialRunner}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(
        properties = {
            "sgca.bootstrap.username=" + IntegrationTest.OPERADOR,
            "sgca.bootstrap.password=" + IntegrationTest.SENHA_OPERADOR,
            "sgca.bootstrap.display-name=Operador de Teste"
        })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {

    String OPERADOR = "operador";
    String SENHA_OPERADOR = "senha-de-teste-123";
}
