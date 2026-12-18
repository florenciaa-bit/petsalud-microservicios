package com.petsalud.clinica.repository;

import com.petsalud.clinica.entity.ExpedienteMedico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ExpedienteMedicoRepository extends JpaRepository<ExpedienteMedico, Long> {

    List<ExpedienteMedico> findByMascotaIdOrderByFechaDesc(Long mascotaId);

    List<ExpedienteMedico> findByProximoControlBetweenAndRecordatorioEnviadoFalse(LocalDate desde, LocalDate hasta);
}
