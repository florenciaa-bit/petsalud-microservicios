package com.petsalud.clinica.cliente;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/** Envia notificaciones a traves de ms-comercio. */
@Component
public class NotificacionesClient {

    private static final Logger log = LoggerFactory.getLogger(NotificacionesClient.class);

    private final RestClient cliente;

    public NotificacionesClient(@Qualifier("clienteComercio") RestClient cliente) {
        this.cliente = cliente;
    }

    /** Devuelve false si el envio fallo, para reintentarlo en la siguiente ejecucion. */
    public boolean enviar(Long usuarioId, String mensaje, String tipo) {
        try {
            cliente.post()
                    .uri("/api/notificaciones/usuario/{id}", usuarioId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("mensaje", mensaje, "tipo", tipo))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            log.warn("No se pudo enviar la notificacion al usuario {}: {}", usuarioId, e.getClass().getSimpleName());
            return false;
        }
    }
}
