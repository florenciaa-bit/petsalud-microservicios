package com.petsalud.common.security;

import java.security.Principal;

/**
 * Usuario obtenido desde el JWT. Los microservicios no comparten base de datos,
 * por lo que la identidad y el rol viajan dentro del token firmado.
 *
 * @param id    identificador del usuario en ms-usuarios (0 para tokens de servicio)
 * @param email correo o nombre del servicio emisor
 * @param rol   rol sin prefijo: CLIENTE, EMPLEADO, GERENTE o SERVICIO
 */
public record UsuarioAutenticado(Long id, String email, String rol) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
