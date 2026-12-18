package com.petsalud.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;

/** Consultas sobre el usuario autenticado, usadas por los ensambladores HATEOAS y las reglas de propiedad. */
public final class Permisos {

    private Permisos() {
    }

    public static boolean esPersonal() {
        return tieneAlguno(Set.of("ROLE_EMPLEADO", "ROLE_GERENTE"));
    }

    public static boolean esGerente() {
        return tieneAlguno(Set.of("ROLE_GERENTE"));
    }

    public static Optional<UsuarioAutenticado> usuarioActual() {
        return usuarioDe(SecurityContextHolder.getContext().getAuthentication());
    }

    public static Optional<UsuarioAutenticado> usuarioDe(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return Optional.of(usuario);
        }
        return Optional.empty();
    }

    /** True si el usuario autenticado es el indicado por id. */
    public static boolean esElUsuario(Authentication auth, Long usuarioId) {
        return usuarioId != null && usuarioDe(auth).map(u -> usuarioId.equals(u.id())).orElse(false);
    }

    private static boolean tieneAlguno(Set<String> roles) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(roles::contains);
    }
}
