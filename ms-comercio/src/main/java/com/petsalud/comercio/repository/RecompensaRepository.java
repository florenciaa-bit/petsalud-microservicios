package com.petsalud.comercio.repository;

import com.petsalud.comercio.entity.Recompensa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecompensaRepository extends JpaRepository<Recompensa, Long> {

    List<Recompensa> findByUsuarioId(Long usuarioId);
}
