package com.sgca;

import org.springframework.boot.SpringApplication;

/** Executa a aplicação localmente com um PostgreSQL em container (sem compose). */
public class TestSgcaApplication {

    public static void main(String[] args) {
        SpringApplication.from(SgcaApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
