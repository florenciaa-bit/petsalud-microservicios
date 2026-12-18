package com.petsalud.clinica.config;

import com.petsalud.common.cliente.ClienteInterno;
import com.petsalud.common.openapi.OpenApiComun;
import com.petsalud.common.security.JwtUtil;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

@Configuration
public class ClinicaConfig {

    private static final String NOMBRE = "ms-clinica";

    @Bean
    public RestClient clienteUsuarios(@Value("${app.servicios.usuarios-url}") String url, JwtUtil jwtUtil) {
        return ClienteInterno.crear(url, jwtUtil, NOMBRE);
    }

    @Bean
    public RestClient clienteComercio(@Value("${app.servicios.comercio-url}") String url, JwtUtil jwtUtil) {
        return ClienteInterno.crear(url, jwtUtil, NOMBRE);
    }

    /** Reloj inyectable para poder probar los recordatorios con una fecha fija. */
    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public OpenAPI clinicaOpenApi(@Value("${app.gateway-url}") String gateway) {
        return OpenApiComun.crear("PetSalud - Microservicio de Clinica",
                "Mascotas, agendamiento de citas, expedientes medicos y recordatorios automaticos de salud.", gateway);
    }
}
