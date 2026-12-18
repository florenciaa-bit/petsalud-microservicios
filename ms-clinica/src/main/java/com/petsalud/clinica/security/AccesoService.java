package com.petsalud.clinica.security;

import com.petsalud.common.security.Permisos;
import com.petsalud.clinica.entity.Mascota;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import com.petsalud.clinica.repository.MascotaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/** Reglas de propiedad para @PreAuthorize: un cliente solo accede a sus mascotas y a lo asociado a ellas. */
@Service("acceso")
public class AccesoService {

    private final MascotaRepository mascotas;
    private final CitaRepository citas;
    private final ExpedienteMedicoRepository expedientes;

    public AccesoService(MascotaRepository mascotas, CitaRepository citas, ExpedienteMedicoRepository expedientes) {
        this.mascotas = mascotas;
        this.citas = citas;
        this.expedientes = expedientes;
    }

    public boolean esUsuario(Authentication auth, Long usuarioId) {
        return Permisos.esElUsuario(auth, usuarioId);
    }

    public boolean esDuenoMascota(Authentication auth, Long mascotaId) {
        return mascotas.findById(mascotaId).map(m -> Permisos.esElUsuario(auth, m.getPropietarioId())).orElse(false);
    }

    public boolean esDuenoCita(Authentication auth, Long citaId) {
        return citas.findById(citaId).map(c -> dueno(auth, c.getMascota())).orElse(false);
    }

    public boolean esDuenoExpediente(Authentication auth, Long expedienteId) {
        return expedientes.findById(expedienteId).map(e -> dueno(auth, e.getMascota())).orElse(false);
    }

    private boolean dueno(Authentication auth, Mascota mascota) {
        return Permisos.esElUsuario(auth, mascota.getPropietarioId());
    }
}
