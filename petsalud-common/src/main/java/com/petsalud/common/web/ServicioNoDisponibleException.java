package com.petsalud.common.web;

/** Se lanza cuando otro microservicio no responde (503). */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
