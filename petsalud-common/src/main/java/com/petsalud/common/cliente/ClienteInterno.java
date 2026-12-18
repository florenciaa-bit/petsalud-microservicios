package com.petsalud.common.cliente;

import com.petsalud.common.security.JwtUtil;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

/**
 * Crea clientes HTTP para llamar a otro microservicio. Cada llamada lleva un token de servicio
 * de corta duracion, firmado con la misma clave, con el rol SERVICIO.
 */
public final class ClienteInterno {

    private ClienteInterno() {
    }

    public static RestClient crear(String urlBase, JwtUtil jwtUtil, String nombreServicio) {
        return RestClient.builder()
                .baseUrl(urlBase)
                .requestInitializer(peticion -> peticion.getHeaders()
                        .set(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generarTokenServicio(nombreServicio)))
                .build();
    }
}
