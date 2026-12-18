package com.petsalud.common.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PermisosTest {

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private UsernamePasswordAuthenticationToken como(long id, String rol) {
        var auth = new UsernamePasswordAuthenticationToken(new UsuarioAutenticado(id, "u@mail.cl", rol), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        return auth;
    }

    @Test
    @DisplayName("PER-U1 sin autenticacion no hay permisos")
    void anonimo() {
        assertThat(Permisos.esPersonal()).isFalse();
        assertThat(Permisos.esGerente()).isFalse();
        assertThat(Permisos.usuarioActual()).isEmpty();
    }

    @Test
    @DisplayName("PER-U2 empleado es personal pero no gerente")
    void empleado() {
        como(2, "EMPLEADO");
        assertThat(Permisos.esPersonal()).isTrue();
        assertThat(Permisos.esGerente()).isFalse();
    }

    @Test
    @DisplayName("PER-U3 gerente es personal y gerente")
    void gerente() {
        como(1, "GERENTE");
        assertThat(Permisos.esPersonal()).isTrue();
        assertThat(Permisos.esGerente()).isTrue();
    }

    @Test
    @DisplayName("PER-U4 esElUsuario compara el id del token")
    void propiedad() {
        var auth = como(5, "CLIENTE");
        assertThat(Permisos.esElUsuario(auth, 5L)).isTrue();
        assertThat(Permisos.esElUsuario(auth, 6L)).isFalse();
        assertThat(Permisos.esElUsuario(auth, null)).isFalse();
    }
}
