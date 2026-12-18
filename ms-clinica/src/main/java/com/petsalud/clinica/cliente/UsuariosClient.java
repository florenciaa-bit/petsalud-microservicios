package com.petsalud.clinica.cliente;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.common.web.ServicioNoDisponibleException;
import com.petsalud.clinica.dto.UsuarioResumen;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Consulta a ms-usuarios para validar propietarios y veterinarios. */
@Component
public class UsuariosClient {

    private final RestClient cliente;

    public UsuariosClient(@Qualifier("clienteUsuarios") RestClient cliente) {
        this.cliente = cliente;
    }

    public UsuarioResumen obtenerResumen(Long usuarioId) {
        try {
            return cliente.get()
                    .uri("/api/usuarios/{id}/resumen", usuarioId)
                    .retrieve()
                    .body(UsuarioResumen.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RecursoNoEncontradoException("Usuario no encontrado");
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("El servicio de usuarios no esta disponible");
        }
    }
}
