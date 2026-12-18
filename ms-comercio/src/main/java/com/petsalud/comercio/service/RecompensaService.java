package com.petsalud.comercio.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.comercio.entity.Recompensa;
import com.petsalud.comercio.repository.RecompensaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RecompensaService {

    private final RecompensaRepository repositorio;
    private final Clock reloj;

    public RecompensaService(RecompensaRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    @Transactional
    public Recompensa asignar(Long usuarioId, int puntos, String descripcion) {
        return repositorio.save(Recompensa.builder()
                .usuarioId(usuarioId)
                .puntos(puntos)
                .descripcion(descripcion)
                .fecha(LocalDateTime.now(reloj))
                .build());
    }

    public Optional<Recompensa> obtener(Long id) {
        return repositorio.findById(id);
    }

    public List<Recompensa> listarPorUsuario(Long usuarioId) {
        return repositorio.findByUsuarioId(usuarioId);
    }

    public int totalPuntos(Long usuarioId) {
        return repositorio.findByUsuarioId(usuarioId).stream().mapToInt(Recompensa::getPuntos).sum();
    }

    @Transactional
    public void eliminar(Long id) {
        repositorio.delete(repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Recompensa no encontrada")));
    }
}
