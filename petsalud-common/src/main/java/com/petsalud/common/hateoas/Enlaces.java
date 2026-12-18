package com.petsalud.common.hateoas;

import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.mvc.BasicLinkBuilder;

/**
 * Enlaces hacia recursos de otros microservicios. Se construyen sobre la URL publica de la
 * peticion actual (el API Gateway, gracias a las cabeceras X-Forwarded-*), asi el cliente
 * siempre navega a traves del gateway.
 */
public final class Enlaces {

    private Enlaces() {
    }

    public static Link externo(String rel, String ruta) {
        String limpia = ruta.startsWith("/") ? ruta.substring(1) : ruta;
        return BasicLinkBuilder.linkToCurrentMapping().slash(limpia).withRel(rel);
    }
}
