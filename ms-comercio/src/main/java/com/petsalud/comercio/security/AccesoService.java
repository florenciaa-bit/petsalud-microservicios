package com.petsalud.comercio.security;

import com.petsalud.common.security.Permisos;
import com.petsalud.comercio.repository.NotificacionRepository;
import com.petsalud.comercio.repository.RecompensaRepository;
import com.petsalud.comercio.repository.VentaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/** Reglas de propiedad para @PreAuthorize: un cliente solo accede a sus compras, puntos y mensajes. */
@Service("acceso")
public class AccesoService {

    private final VentaRepository ventas;
    private final RecompensaRepository recompensas;
    private final NotificacionRepository notificaciones;

    public AccesoService(VentaRepository ventas, RecompensaRepository recompensas, NotificacionRepository notificaciones) {
        this.ventas = ventas;
        this.recompensas = recompensas;
        this.notificaciones = notificaciones;
    }

    public boolean esUsuario(Authentication auth, Long usuarioId) {
        return Permisos.esElUsuario(auth, usuarioId);
    }

    public boolean esDuenoVenta(Authentication auth, Long ventaId) {
        return ventas.findById(ventaId).map(v -> Permisos.esElUsuario(auth, v.getUsuarioId())).orElse(false);
    }

    public boolean esDuenoRecompensa(Authentication auth, Long recompensaId) {
        return recompensas.findById(recompensaId).map(r -> Permisos.esElUsuario(auth, r.getUsuarioId())).orElse(false);
    }

    public boolean esDuenoNotificacion(Authentication auth, Long notificacionId) {
        return notificaciones.findById(notificacionId).map(n -> Permisos.esElUsuario(auth, n.getUsuarioId())).orElse(false);
    }
}
