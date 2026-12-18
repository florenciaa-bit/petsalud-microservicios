package com.petsalud.clinica.service;

import com.petsalud.common.web.ConflictoException;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.clinica.cliente.UsuariosClient;
import com.petsalud.clinica.dto.UsuarioResumen;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.Mascota;
import com.petsalud.clinica.repository.CitaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas de negocio del agendamiento, con repositorio y cliente de usuarios simulados. */
@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 15, 9, 0);
    private static final LocalDateTime MANANA = AHORA.plusDays(1);

    @Mock private CitaRepository repositorio;
    @Mock private MascotaService mascotas;
    @Mock private UsuariosClient usuarios;

    private CitaService servicio;
    private final Mascota luna = Mascota.builder().id(1L).nombre("Luna").propietarioId(10L).build();

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
        servicio = new CitaService(repositorio, mascotas, usuarios, reloj);
    }

    @Test
    @DisplayName("CIT-U1 agenda la cita en estado Agendada cuando todo es valido")
    void agendar() {
        when(mascotas.buscar(1L)).thenReturn(luna);
        when(usuarios.obtenerResumen(2L)).thenReturn(new UsuarioResumen(2L, "Vet", "P", "EMPLEADO"));
        when(repositorio.existsByVeterinarioIdAndFechaHoraBetweenAndEstadoNot(eq(2L), any(), any(), eq(Cita.CANCELADA)))
                .thenReturn(false);
        when(repositorio.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));

        Cita cita = servicio.agendar(1L, 2L, MANANA, "Control");

        assertThat(cita.getEstado()).isEqualTo(Cita.AGENDADA);
        assertThat(cita.getMascota()).isEqualTo(luna);
        assertThat(cita.getVeterinarioId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("CIT-U2 rechaza fechas pasadas")
    void fechaPasada() {
        when(mascotas.buscar(1L)).thenReturn(luna);

        assertThatThrownBy(() -> servicio.agendar(1L, 2L, AHORA.minusHours(1), "Control"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("futura");
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("CIT-U3 rechaza un veterinario que no tiene rol EMPLEADO")
    void veterinarioInvalido() {
        when(mascotas.buscar(1L)).thenReturn(luna);
        when(usuarios.obtenerResumen(10L)).thenReturn(new UsuarioResumen(10L, "Ana", "P", "CLIENTE"));

        assertThatThrownBy(() -> servicio.agendar(1L, 10L, MANANA, "Control"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("EMPLEADO");
    }

    @Test
    @DisplayName("CIT-U4 rechaza un horario ya ocupado por el veterinario (409)")
    void horarioOcupado() {
        when(mascotas.buscar(1L)).thenReturn(luna);
        when(usuarios.obtenerResumen(2L)).thenReturn(new UsuarioResumen(2L, "Vet", "P", "EMPLEADO"));
        when(repositorio.existsByVeterinarioIdAndFechaHoraBetweenAndEstadoNot(eq(2L), any(), any(), eq(Cita.CANCELADA)))
                .thenReturn(true);

        assertThatThrownBy(() -> servicio.agendar(1L, 2L, MANANA, "Control")).isInstanceOf(ConflictoException.class);
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("CIT-U5 cancelar conserva la cita con estado Cancelada")
    void cancelar() {
        Cita cita = Cita.builder().id(5L).mascota(luna).estado(Cita.AGENDADA).build();
        when(repositorio.findById(5L)).thenReturn(Optional.of(cita));
        when(repositorio.save(cita)).thenReturn(cita);

        assertThat(servicio.cancelar(5L).getEstado()).isEqualTo(Cita.CANCELADA);
    }

    @Test
    @DisplayName("CIT-U6 estado desconocido o cita inexistente generan error")
    void validaciones() {
        assertThatThrownBy(() -> servicio.actualizarEstado(5L, "Perdida")).isInstanceOf(IllegalArgumentException.class);
        when(repositorio.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.actualizarEstado(99L, "Completada")).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicio.listarEntreFechas(MANANA, AHORA)).isInstanceOf(IllegalArgumentException.class);
    }
}
