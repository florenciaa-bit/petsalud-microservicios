package com.petsalud.comercio.config;

import com.petsalud.common.openapi.OpenApiComun;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ComercioConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public OpenAPI comercioOpenApi(@Value("${app.gateway-url}") String gateway) {
        return OpenApiComun.crear("PetSalud - Microservicio de Comercio",
                "Inventario en tiempo real, ventas, pedidos automaticos a proveedores, programa de puntos, "
                        + "notificaciones y reportes de demanda.", gateway);
    }
}
