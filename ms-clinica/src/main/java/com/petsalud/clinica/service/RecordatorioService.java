package com.petsalud.clinica.service;

import com.petsalud.clinica.cliente.NotificacionesClient;
import com.petsalud.clinica.dto.ResultadoRecordatorios;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Recordatorios automaticos: citas de las proximas 24 horas y controles, vacunas o desparasitaciones
 * cercanos. Los envia como notificaciones a traves de ms-comercio.
 */
@Service
public class RecordatorioService {

    private static final Logger log = LoggerFactory.getLogger(RecordatorioService.class);
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM 'a las' HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<String> ESTADOS_ACTIVOS = List.of(Cita.AGENDADA, "Confirmada");

    private final CitaRepository citas;
    private final ExpedienteMedicoRepository expedientes;
    private final NotificacionesClient notificaciones;
    private final Clock reloj;
    private final int diasAnticipacion;

    public RecordatorioService(CitaRepository citas, ExpedienteMedicoRepository expedientes,
                               NotificacionesClient notificaciones, Clock reloj,
                               @Value("${app.recordatorios.dias-anticipacion-control:3}") int diasAnticipacion) {
        this.citas = citas;
        this.expedientes = expedientes;
        this.notificaciones = notificaciones;
        this.reloj = reloj;
        this.diasAnticipacion = diasAnticipacion;
    }

    @Scheduled(cron = "${app.recordatorios.cron:0 0 8 * * *}")
    public void programado() {
        ResultadoRecordatorios r = ejecutar();
        log.info("Recordatorios enviados: citas={} controles={} fallidos={}", r.citas(), r.controles(), r.fallidos());
    }

    @Transactional
    public ResultadoRecordatorios ejecutar() {
        int enviadosCitas = 0;
        int enviadosControles = 0;
        int fallidos = 0;

        LocalDateTime ahora = LocalDateTime.now(reloj);
        for (Cita cita : citas.findByFechaHoraBetweenAndRecordatorioEnviadoFalseAndEstadoIn(
                ahora, ahora.plusHours(24), ESTADOS_ACTIVOS)) {
            String mensaje = "Recordatorio: " + cita.getMascota().getNombre() + " tiene una cita el "
                    + cita.getFechaHora().format(FECHA_HORA) + ".";
            if (notificaciones.enviar(cita.getMascota().getPropietarioId(), mensaje, "Recordatorio")) {
                cita.setRecordatorioEnviado(true);
                enviadosCitas++;
            } else {
                fallidos++;
            }
        }

        LocalDate hoy = LocalDate.now(reloj);
        for (ExpedienteMedico registro : expedientes.findByProximoControlBetweenAndRecordatorioEnviadoFalse(
                hoy, hoy.plusDays(diasAnticipacion))) {
            String tipo = registro.getTipo().name().toLowerCase(Locale.ROOT);
            String mensaje = "Recordatorio de salud: " + registro.getMascota().getNombre() + " tiene pendiente su "
                    + tipo + " el " + registro.getProximoControl().format(FECHA) + ".";
            if (notificaciones.enviar(registro.getMascota().getPropietarioId(), mensaje, "Recordatorio de salud")) {
                registro.setRecordatorioEnviado(true);
                enviadosControles++;
            } else {
                fallidos++;
            }
        }
        return new ResultadoRecordatorios(enviadosCitas, enviadosControles, fallidos);
    }
}
