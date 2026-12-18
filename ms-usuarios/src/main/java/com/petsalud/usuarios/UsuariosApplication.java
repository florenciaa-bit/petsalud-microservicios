package com.petsalud.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de usuarios. Puerto 8081, base de datos petsalud_usuarios. */
@SpringBootApplication(scanBasePackages = {"com.petsalud.usuarios", "com.petsalud.common"})
public class UsuariosApplication {

    public static void main(String[] args) {
        SpringApplication.run(UsuariosApplication.class, args);
    }
}
