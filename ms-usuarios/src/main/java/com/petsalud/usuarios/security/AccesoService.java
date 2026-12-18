package com.petsalud.usuarios.security;

import com.petsalud.common.security.Permisos;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/** Reglas de propiedad usadas en @PreAuthorize: un cliente solo accede a su propio perfil. */
@Service("acceso")
public class AccesoService {

    public boolean esUsuario(Authentication auth, Long usuarioId) {
        return Permisos.esElUsuario(auth, usuarioId);
    }
}
