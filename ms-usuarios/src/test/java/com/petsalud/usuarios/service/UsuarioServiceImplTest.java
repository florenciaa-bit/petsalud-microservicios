package com.petsalud.usuarios.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias del servicio de usuarios, con el repositorio simulado. */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository repositorio;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UsuarioServiceImpl servicio;

    @BeforeEach
    void preparar() {
        servicio = new UsuarioServiceImpl(repositorio, encoder);
    }

    private RegistroRequest registro(String email) {
        return new RegistroRequest(email, "Clave2026x", "Ana", "Perez", null, null);
    }

    @Test
    @DisplayName("USR-U1 registrar guarda la clave con BCrypt y fuerza el rol CLIENTE")
    void registrar() {
        when(repositorio.findByEmail("ana@mail.cl")).thenReturn(Optional.empty());
        when(repositorio.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        servicio.registrar(registro("ana@mail.cl"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorio).save(guardado.capture());
        assertThat(guardado.getValue().getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(guardado.getValue().getPassword()).startsWith("$2a$").isNotEqualTo("Clave2026x");
        assertThat(encoder.matches("Clave2026x", guardado.getValue().getPassword())).isTrue();
    }

    @Test
    @DisplayName("USR-U2 registrar rechaza un correo ya registrado")
    void correoDuplicado() {
        when(repositorio.findByEmail("ana@mail.cl")).thenReturn(Optional.of(new Usuario()));

        assertThatThrownBy(() -> servicio.registrar(registro("ana@mail.cl")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ya esta registrado");
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("USR-U3 autenticar acepta solo la clave correcta")
    void autenticar() {
        Usuario ana = Usuario.builder().id(1L).email("ana@mail.cl").password(encoder.encode("Clave2026x")).rol(Rol.CLIENTE).build();
        when(repositorio.findByEmail("ana@mail.cl")).thenReturn(Optional.of(ana));

        assertThat(servicio.autenticar("ana@mail.cl", "Clave2026x")).contains(ana);
        assertThat(servicio.autenticar("ana@mail.cl", "incorrecta")).isEmpty();
    }

    @Test
    @DisplayName("USR-U4 autenticar con correo inexistente no revela nada")
    void correoInexistente() {
        when(repositorio.findByEmail("nadie@mail.cl")).thenReturn(Optional.empty());

        assertThat(servicio.autenticar("nadie@mail.cl", "x")).isEmpty();
    }

    @Test
    @DisplayName("USR-U5 cambiar el rol de un usuario inexistente lanza 404")
    void rolUsuarioInexistente() {
        when(repositorio.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.cambiarRol(99L, Rol.GERENTE)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
