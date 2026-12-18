package com.petsalud.clinica.repository;

import com.petsalud.clinica.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByMascotaId(Long mascotaId);

    List<Cita> findByVeterinarioId(Long veterinarioId);

    List<Cita> findByFechaHoraBetween(LocalDateTime inicio, LocalDateTime fin);

    /** Detecta si el veterinario ya tiene una cita activa cerca del horario pedido. */
    boolean existsByVeterinarioIdAndFechaHoraBetweenAndEstadoNot(Long veterinarioId, LocalDateTime desde,
                                                                LocalDateTime hasta, String estado);

    List<Cita> findByFechaHoraBetweenAndRecordatorioEnviadoFalseAndEstadoIn(LocalDateTime desde, LocalDateTime hasta,
                                                                            Collection<String> estados);
}
