package com.petsalud.clinica.service;

import com.petsalud.common.web.ConflictoException;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.clinica.cliente.UsuariosClient;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.Mascota;
import com.petsalud.clinica.repository.CitaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class CitaService {

    /** Duracion de referencia de una consulta: no se aceptan dos citas del mismo veterinario a menos de 30 minutos. */
    static final long MINUTOS_BLOQUE = 30;
    static final Set<String> ESTADOS = Set.of(Cita.AGENDADA, "Confirmada", "Completada", Cita.CANCELADA);

    private final CitaRepository repositorio;
    private final MascotaService mascotas;
    private final UsuariosClient usuarios;
    private final Clock reloj;

    public CitaService(CitaRepository repositorio, MascotaService mascotas, UsuariosClient usuarios, Clock reloj) {
        this.repositorio = repositorio;
        this.mascotas = mascotas;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    /**
     * Agenda una cita validando que la fecha sea futura, que el veterinario exista con rol EMPLEADO
     * y que no tenga otra cita en el mismo bloque horario (integridad de la reserva).
     */
    @Transactional
    public Cita agendar(Long mascotaId, Long veterinarioId, LocalDateTime fechaHora, String motivo) {
        Mascota mascota = mascotas.buscar(mascotaId);
        if (!fechaHora.isAfter(LocalDateTime.now(reloj))) {
            throw new IllegalArgumentException("La fecha de la cita debe ser futura");
        }
        if (!"EMPLEADO".equals(usuarios.obtenerResumen(veterinarioId).rol())) {
            throw new IllegalArgumentException("El veterinario indicado no tiene rol EMPLEADO");
        }
        boolean ocupado = repositorio.existsByVeterinarioIdAndFechaHoraBetweenAndEstadoNot(veterinarioId,
                fechaHora.minusMinutes(MINUTOS_BLOQUE - 1), fechaHora.plusMinutes(MINUTOS_BLOQUE - 1), Cita.CANCELADA);
        if (ocupado) {
            throw new ConflictoException("El veterinario ya tiene una cita en ese horario");
        }
        return repositorio.save(Cita.builder()
                .mascota(mascota)
                .veterinarioId(veterinarioId)
                .fechaHora(fechaHora)
                .estado(Cita.AGENDADA)
                .motivo(motivo)
                .build());
    }

    public Optional<Cita> obtener(Long id) {
        return repositorio.findById(id);
    }

    public List<Cita> listar() {
        return repositorio.findAll();
    }

    @Transactional
    public Cita actualizarEstado(Long id, String estado) {
        if (!ESTADOS.contains(estado)) {
            throw new IllegalArgumentException("Estado invalido. Valores permitidos: " + String.join(", ", ESTADOS));
        }
        Cita cita = buscar(id);
        cita.setEstado(estado);
        return repositorio.save(cita);
    }

    /** Cancela la cita sin borrarla, para conservar el historial. */
    @Transactional
    public Cita cancelar(Long id) {
        Cita cita = buscar(id);
        cita.setEstado(Cita.CANCELADA);
        return repositorio.save(cita);
    }

    public List<Cita> listarPorMascota(Long mascotaId) {
        return repositorio.findByMascotaId(mascotaId);
    }

    public List<Cita> listarPorVeterinario(Long veterinarioId) {
        return repositorio.findByVeterinarioId(veterinarioId);
    }

    public List<Cita> listarEntreFechas(LocalDateTime inicio, LocalDateTime fin) {
        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La fecha de fin debe ser posterior a la de inicio");
        }
        return repositorio.findByFechaHoraBetween(inicio, fin);
    }

    private Cita buscar(Long id) {
        return repositorio.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
    }
}
