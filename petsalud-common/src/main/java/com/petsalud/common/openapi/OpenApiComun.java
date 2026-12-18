package com.petsalud.common.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import java.util.List;

/** Base comun del contrato OpenAPI de cada microservicio. */
public final class OpenApiComun {

    public static final String ESQUEMA_JWT = "bearerAuth";

    private OpenApiComun() {
    }

    /**
     * @param servidor URL publica. Se usa la del API Gateway para que Swagger UI pruebe
     *                 los endpoints por el mismo camino que un cliente real.
     */
    public static OpenAPI crear(String titulo, String descripcion, String servidor) {
        return new OpenAPI()
                .info(new Info()
                        .title(titulo)
                        .version("v1.0.0")
                        .description(descripcion + """


                                Las respuestas usan HAL (application/hal+json) con enlaces HATEOAS en `_links`.
                                Las acciones que aparecen como enlace dependen del rol del usuario.
                                Para probar: POST /api/auth/login, copiar el token y pegarlo en Authorize.""")
                        .contact(new Contact().name("Grupo 12 - Desarrollo Backend II"))
                        .license(new License().name("Uso academico")))
                .servers(List.of(new Server().url(servidor).description("API Gateway")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                                .name(ESQUEMA_JWT)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token JWT obtenido en POST /api/auth/login. Expira en una hora.")));
    }
}
