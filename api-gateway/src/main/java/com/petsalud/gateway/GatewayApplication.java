package com.petsalud.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway de PetSalud (puerto 8080). Es el unico punto de entrada para los clientes:
 * enruta cada ruta /api/** al microservicio que corresponde y publica un Swagger UI unificado.
 * La validacion del JWT la hace cada microservicio, asi ninguno confia ciegamente en la red interna.
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
