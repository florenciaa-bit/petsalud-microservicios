package com.petsalud.clinica.service;

import com.petsalud.clinica.cliente.NotificacionesClient;
import com.petsalud.clinica.dto.ResultadoRecordatorios;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.entity.Mascota;
import com.petsalud.clinica.entity.TipoRegistro;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Recordatorios automaticos con una fecha fija y el envio de notificaciones simulado. */
@ExtendWith(MockitoExtension.class)
class RecordatorioServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 15, 8, 0);

    @Mock private CitaRepository citas;
    @Mock private ExpedienteMedicoRepository expedientes;
    @Mock private NotificacionesClient notificaciones;

    private RecordatorioService servicio;
    private final Mascota luna = Mascota.builder().id(1L).nombre("Luna").propietarioId(10L).build();

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
        servicio = new RecordatorioService(citas, expedientes, notificaciones, reloj, 3);
    }

    @Test
    @DisplayName("REC-U1 notifica al propietario las citas de las proximas 24 horas y las marca")
    void recordatorioCita() {
        Cita cita = Cita.builder().id(1L).mascota(luna).fechaHora(AHORA.plusHours(5)).estado(Cita.AGENDADA).build();
        when(citas.findByFechaHoraBetweenAndRecordatorioEnviadoFalseAndEstadoIn(eq(AHORA), eq(AHORA.plusHours(24)), any()))
                .thenReturn(List.of(cita));
        when(expedientes.findByProximoControlBetweenAndRecordatorioEnviadoFalse(any(), any())).thenReturn(List.of());
        when(notificaciones.enviar(eq(10L), contains("Luna"), eq("Recordatorio"))).thenReturn(true);

        ResultadoRecordatorios r = servicio.ejecutar();

        assertThat(r).isEqualTo(new ResultadoRecordatorios(1, 0, 0));
        assertThat(cita.isRecordatorioEnviado()).isTrue();
    }

    @Test
    @DisplayName("REC-U2 avisa vacunas y controles de los proximos 3 dias")
    void recordatorioControl() {
        ExpedienteMedico vacuna = ExpedienteMedico.builder().id(3L).mascota(luna).tipo(TipoRegistro.VACUNA)
                .proximoControl(LocalDate.of(2026, 12, 17)).build();
        when(citas.findByFechaHoraBetweenAndRecordatorioEnviadoFalseAndEstadoIn(any(), any(), any())).thenReturn(List.of());
        when(expedientes.findByProximoControlBetweenAndRecordatorioEnviadoFalse(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 18)))
                .thenReturn(List.of(vacuna));
        when(notificaciones.enviar(eq(10L), contains("vacuna"), eq("Recordatorio de salud"))).thenReturn(true);

        assertThat(servicio.ejecutar()).isEqualTo(new ResultadoRecordatorios(0, 1, 0));
        assertThat(vacuna.isRecordatorioEnviado()).isTrue();
    }

    @Test
    @DisplayName("REC-U3 si falla el envio no se marca, para reintentarlo despues")
    void envioFallido() {
        Cita cita = Cita.builder().id(1L).mascota(luna).fechaHora(AHORA.plusHours(2)).estado(Cita.AGENDADA).build();
        when(citas.findByFechaHoraBetweenAndRecordatorioEnviadoFalseAndEstadoIn(any(), any(), any())).thenReturn(List.of(cita));
        when(expedientes.findByProximoControlBetweenAndRecordatorioEnviadoFalse(any(), any())).thenReturn(List.of());
        when(notificaciones.enviar(eq(10L), anyString(), anyString())).thenReturn(false);

        assertThat(servicio.ejecutar()).isEqualTo(new ResultadoRecordatorios(0, 0, 1));
        assertThat(cita.isRecordatorioEnviado()).isFalse();
        verify(notificaciones).enviar(eq(10L), anyString(), anyString());
    }
}
