package com.petsalud.comercio.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.comercio.dto.CampanaRequest;
import com.petsalud.comercio.entity.Notificacion;
import com.petsalud.comercio.repository.NotificacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class NotificacionService {

    private final NotificacionRepository repositorio;
    private final Clock reloj;

    public NotificacionService(NotificacionRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    @Transactional
    public Notificacion enviar(Long usuarioId, String mensaje, String tipo) {
        return repositorio.save(Notificacion.builder()
                .usuarioId(usuarioId)
                .mensaje(mensaje)
                .tipo(tipo)
                .fecha(LocalDateTime.now(reloj))
                .leida(false)
                .build());
    }

    /** Envia el mismo mensaje a varios usuarios: promociones, campanas de adopcion o eventos. */
    @Transactional
    public List<Notificacion> enviarCampana(CampanaRequest campana) {
        return campana.usuarioIds().stream().distinct()
                .map(id -> enviar(id, campana.mensaje(), campana.tipo()))
                .toList();
    }

    public Optional<Notificacion> obtener(Long id) {
        return repositorio.findById(id);
    }

    public List<Notificacion> listarPorUsuario(Long usuarioId) {
        return repositorio.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public List<Notificacion> listarNoLeidas(Long usuarioId) {
        return repositorio.findByUsuarioIdAndLeidaFalseOrderByFechaDesc(usuarioId);
    }

    @Transactional
    public Notificacion marcarLeida(Long id) {
        Notificacion notificacion = buscar(id);
        notificacion.setLeida(true);
        return repositorio.save(notificacion);
    }

    @Transactional
    public void eliminar(Long id) {
        repositorio.delete(buscar(id));
    }

    private Notificacion buscar(Long id) {
        return repositorio.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Notificacion no encontrada"));
    }
}
