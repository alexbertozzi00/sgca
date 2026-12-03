package com.sgca;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SgcaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SgcaApplication.class, args);
    }
}
