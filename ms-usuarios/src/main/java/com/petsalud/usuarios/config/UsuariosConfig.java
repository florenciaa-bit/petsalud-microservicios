package com.petsalud.usuarios.config;

import com.petsalud.common.openapi.OpenApiComun;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class UsuariosConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public OpenAPI usuariosOpenApi(@Value("${app.gateway-url}") String gateway) {
        return OpenApiComun.crear("PetSalud - Microservicio de Usuarios",
                "Registro de clientes, inicio de sesion con JWT, perfiles y administracion de roles.", gateway);
    }
}
